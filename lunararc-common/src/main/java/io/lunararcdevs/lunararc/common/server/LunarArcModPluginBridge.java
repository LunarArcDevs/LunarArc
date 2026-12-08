package io.lunararcdevs.lunararc.common.server;

import io.lunararcdevs.lunararc.api.Unsafe;
import org.bukkit.plugin.java.PluginClassLoader;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public final class LunarArcModPluginBridge {
    private static final CopyOnWriteArrayList<PluginClassLoader> PLUGINS = new CopyOnWriteArrayList<>();
    private static final Set<String> MISSING = ConcurrentHashMap.newKeySet();
    private static final ThreadLocal<Boolean> SEARCHING = new ThreadLocal<>();

    private LunarArcModPluginBridge() {}

    public static void register(PluginClassLoader loader) {
        PLUGINS.addIfAbsent(loader);
        MISSING.clear();
    }

    public static void unregister(PluginClassLoader loader) {
        PLUGINS.remove(loader);
    }

    private static Field field(Class<?> type, String name) {
        for (Class<?> c = type; c != null; c = c.getSuperclass()) {
            try {
                return c.getDeclaredField(name);
            } catch (NoSuchFieldException ignored) {
            }
        }
        return null;
    }

    private static Object read(Object target, Field field) {
        return field == null ? null : Unsafe.getObject(target, Unsafe.objectFieldOffset(field));
    }

    public static void install(ClassLoader modLoader) {
        Class<?> type = modLoader.getClass();
        boolean module = false;
        for (Class<?> c = type; c != null; c = c.getSuperclass()) {
            if ("cpw.mods.cl.ModuleClassLoader".equals(c.getName())) module = true;
        }
        if (type.getName().endsWith(".launch.knot.KnotClassLoader")) {
            installKnot(modLoader);
            return;
        }
        Field fallback = field(type, "fallbackClassLoader");
        if (!module || fallback == null) return;
        try {
            java.util.List<ClassLoader> delegates = new java.util.ArrayList<>();
            ClassLoader previous = (ClassLoader) read(modLoader, fallback);
            if (previous != null) {
                delegates.add(previous);
            } else {
                ClassLoader parent = (ClassLoader) read(modLoader, field(type, "parent"));
                if (parent != null) delegates.add(parent);
                Object all = read(modLoader, field(type, "allParentLoaders"));
                if (all instanceof java.util.Collection<?> loaders) {
                    for (Object loader : loaders) if (loader instanceof ClassLoader cl && !delegates.contains(cl)) delegates.add(cl);
                }
            }
            Method setter = type.getMethod("setFallbackClassLoader", ClassLoader.class);
            setter.invoke(modLoader, new PluginFallback(delegates));
        } catch (ReflectiveOperationException | RuntimeException unavailable) {
            org.slf4j.LoggerFactory.getLogger("LunarArc").warn("Mods will not be able to load classes from plugins: {}", unavailable.toString());
            return;
        }
        exposePluginsAsMods(modLoader);
    }

    private static void installKnot(ClassLoader knot) {
        try {
            Object owner = knot;
            Field target = field(knot.getClass(), "originalLoader");
            if (knot.getClass().getName().startsWith("net.fabricmc.")) {
                owner = read(knot, field(knot.getClass(), "delegate"));
                target = owner == null ? null : field(owner.getClass(), "parentClassLoader");
            }
            if (target == null || !(read(owner, target) instanceof ClassLoader parent)) {
                throw new IllegalStateException("unrecognised Knot class loader");
            }
            Unsafe.putObject(owner, Unsafe.objectFieldOffset(target), new KnotFallback(parent));
        } catch (RuntimeException unavailable) {
            org.slf4j.LoggerFactory.getLogger("LunarArc").warn("Mods will not be able to load classes from plugins: {}", unavailable.toString());
        }
    }

    private static java.net.URL pluginResource(String name) {
        if (!name.endsWith(".class") || SEARCHING.get() != null) return null;
        for (PluginClassLoader plugin : PLUGINS) {
            java.net.URL found = plugin.findResource(name);
            if (found != null) return found;
        }
        return null;
    }

    private static final class KnotFallback extends ClassLoader {
        private KnotFallback(ClassLoader parent) {
            super(parent);
        }

        @Override
        protected Class<?> findClass(String name) throws ClassNotFoundException {
            return find(name);
        }

        @Override
        public java.net.URL getResource(String name) {
            java.net.URL found = super.getResource(name);
            if (found != null) return found;
            java.net.URL plugin = pluginResource(name);
            if (plugin == null) return null;
            try {
                return java.net.URL.of(java.net.URI.create("lunararc-plugin:" + name.replace(" ", "%20")), new java.net.URLStreamHandler() {
                    @Override
                    protected java.net.URLConnection openConnection(java.net.URL url) throws java.io.IOException {
                        return plugin.openConnection();
                    }
                });
            } catch (java.net.MalformedURLException invalid) {
                return null;
            }
        }
    }

    private static final java.util.Map<String, String> PLUGIN_MODS = java.util.Map.of("luckperms", "LuckPerms");

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void exposePluginsAsMods(ClassLoader modLoader) {
        for (String name : new String[] {"net.neoforged.fml.ModList", "net.minecraftforge.fml.ModList"}) {
            try {
                Class<?> list = Class.forName(name, false, modLoader);
                Object instance = list.getMethod("get").invoke(null);
                Field indexed = field(list, "indexedMods");
                if (instance == null || indexed == null) continue;
                long offset = Unsafe.objectFieldOffset(indexed);
                if (Unsafe.getObject(instance, offset) instanceof java.util.Map current) {
                    Unsafe.putObject(instance, offset, new PluginAwareMods(current));
                    return;
                }
            } catch (ReflectiveOperationException | RuntimeException | LinkageError unavailable) {
            }
        }
    }

    private static boolean pluginEnabled(String name) {
        org.bukkit.Server server = org.bukkit.Bukkit.getServer();
        return server != null && server.getPluginManager().isPluginEnabled(name);
    }

    /** Lets mods that gate on {@code ModList#isLoaded} see a plugin-provided LuckPerms. */
    private static final class PluginAwareMods extends com.google.common.collect.ForwardingMap<String, Object> {
        private final java.util.Map<String, Object> delegate;

        private PluginAwareMods(java.util.Map<String, Object> delegate) {
            this.delegate = delegate;
        }

        @Override
        protected java.util.Map<String, Object> delegate() {
            return delegate;
        }

        @Override
        public boolean containsKey(Object key) {
            if (delegate.containsKey(key)) return true;
            String plugin = key instanceof String id ? PLUGIN_MODS.get(id) : null;
            return plugin != null && pluginEnabled(plugin);
        }
    }

    private static Class<?> find(String name) throws ClassNotFoundException {
        if (PLUGINS.isEmpty() || MISSING.contains(name) || SEARCHING.get() != null) throw new ClassNotFoundException(name);
        SEARCHING.set(Boolean.TRUE);
        try {
            for (PluginClassLoader plugin : PLUGINS) {
                try {
                    return plugin.findClassFromOwnSpace(name);
                } catch (ClassNotFoundException ignored) {
                }
            }
        } finally {
            SEARCHING.remove();
        }
        MISSING.add(name);
        throw new ClassNotFoundException(name);
    }

    private static final class PluginFallback extends ClassLoader {
        private final java.util.List<ClassLoader> delegates;

        private PluginFallback(java.util.List<ClassLoader> delegates) {
            super(null);
            this.delegates = delegates;
        }

        @Override
        protected Class<?> findClass(String name) throws ClassNotFoundException {
            for (ClassLoader delegate : delegates) {
                try {
                    return delegate.loadClass(name);
                } catch (ClassNotFoundException ignored) {
                }
            }
            return find(name);
        }

        @Override
        protected java.net.URL findResource(String name) {
            for (ClassLoader delegate : delegates) {
                java.net.URL url = delegate.getResource(name);
                if (url != null) return url;
            }
            return null;
        }

        @Override
        protected java.util.Enumeration<java.net.URL> findResources(String name) throws java.io.IOException {
            java.util.List<java.net.URL> found = new java.util.ArrayList<>();
            for (ClassLoader delegate : delegates) found.addAll(java.util.Collections.list(delegate.getResources(name)));
            return java.util.Collections.enumeration(found);
        }
    }
}
