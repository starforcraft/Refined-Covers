package com.ultramega.refinedcovers.common;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;

import com.google.common.base.CaseFormat;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

import static com.ultramega.refinedcovers.common.RefinedCovers.MOD_ID;
import static com.ultramega.refinedcovers.common.RefinedCovers.createRefinedCoversIdentifier;

@EventBusSubscriber(modid = MOD_ID)
public final class RegisterTests {
    private static final List<Class<?>> TEST_CLASSES = List.of(
        CoverPlacementTest.class,
        CoverNetworkTest.class,
        CoverStorageTest.class,
        CoverPastingTest.class,
        CoverRotationTest.class,
        CoverRemovalTest.class,
        CoverShapeTest.class,
        CoverAppearanceTest.class,
        CoverRecipeTest.class
    );
    private static final Identifier STRUCTURE = createRefinedCoversIdentifier("empty_9x9");
    private static final int MAX_TICKS = 200;

    private RegisterTests() {
    }

    @SubscribeEvent
    public static void registerTestFunctions(final RegisterEvent e) {
        e.register(Registries.TEST_FUNCTION, helper -> getTests().forEach((name, test) ->
            helper.register(createRefinedCoversIdentifier(name), test)));
    }

    @SubscribeEvent
    public static void registerTests(final RegisterGameTestsEvent e) {
        final Holder<TestEnvironmentDefinition<?>> environment = e.registerEnvironment(
            createRefinedCoversIdentifier("default")
        );
        for (final String name : getTests().keySet()) {
            final Identifier id = createRefinedCoversIdentifier(name);
            e.registerTest(id, new FunctionGameTestInstance(
                ResourceKey.create(Registries.TEST_FUNCTION, id),
                new TestData<>(environment, STRUCTURE, MAX_TICKS, 0, true)
            ));
        }
    }

    private static Map<String, Consumer<GameTestHelper>> getTests() {
        final Map<String, Consumer<GameTestHelper>> tests = new TreeMap<>();
        for (final Class<?> testClass : TEST_CLASSES) {
            for (final Method method : testClass.getMethods()) {
                if (method.getAnnotation(MinecraftIntegrationTest.class) != null
                    && tests.put(getName(testClass, method), helper -> run(method, helper)) != null) {
                    throw new IllegalStateException("Duplicate test: " + method);
                }
            }
        }
        return tests;
    }

    private static String getName(final Class<?> testClass, final Method method) {
        return CaseFormat.UPPER_CAMEL.to(CaseFormat.LOWER_UNDERSCORE, testClass.getSimpleName().replace("Test", ""))
            + "_"
            + CaseFormat.LOWER_CAMEL.to(CaseFormat.LOWER_UNDERSCORE, method.getName());
    }

    private static void run(final Method method, final GameTestHelper helper) {
        try {
            method.invoke(null, helper);
        } catch (final InvocationTargetException e) {
            if (e.getCause() instanceof RuntimeException cause) {
                throw cause;
            }
            throw new IllegalStateException(e.getCause());
        } catch (final IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }
}
