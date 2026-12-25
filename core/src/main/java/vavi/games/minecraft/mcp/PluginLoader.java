/*
 * Copyright (c) 2026 by Naohide Sano, All rights reserved.
 *
 * Programmed by Naohide Sano
 */

package vavi.games.minecraft.mcp;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.Enumeration;
import java.util.ServiceLoader;

import vavi.games.minecraft.mcp.spi.GameClientProvider;


/**
 * Loads the plugin for a minecraft version.
 * <p>
 * Plugins are in the directories {@code plugins/${version}/} on the class path. Each directory contains the plugin and
 * the version dependent libraries. Those libraries have the same class names for every version,
 * so each plugin gets its own class loader.
 *
 * @author <a href="mailto:umjammer@gmail.com">Naohide Sano</a> (nsano)
 * @version 0.00 2026-12-24 nsano initial version <br>
 */
public final class PluginLoader {

    private PluginLoader() {}

    private static final String SERVICE = "META-INF/services/" + GameClientProvider.class.getName();

    /** Looks up the plugin directory before the parent. */
    private static class PluginClassLoader extends URLClassLoader {

        PluginClassLoader(URL url, ClassLoader parent) {
            super("minecraft-plugin", new URL[] {url}, parent);
        }

        @Override
        protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
            synchronized (getClassLoadingLock(name)) {
                Class<?> c = findLoadedClass(name);
                if (c == null) {
                    if (findResource(name.replace('.', '/') + ".class") == null) return super.loadClass(name, resolve);
                    c = findClass(name);
                }
                if (resolve) resolveClass(c);
                return c;
            }
        }

        @Override
        public URL getResource(String name) {
            URL url = findResource(name);
            return url != null ? url : super.getResource(name);
        }

        /** services of the parent must not be visible as the plugin's */
        @Override
        public Enumeration<URL> getResources(String name) throws IOException {
            return name.equals(SERVICE) ? findResources(name) : super.getResources(name);
        }
    }

    /**
     * @param version minecraft version, e.g. "26.3"
     * @throws IllegalArgumentException no plugin for the version
     */
    public static GameClientProvider load(String version) {
        ClassLoader parent = PluginLoader.class.getClassLoader();
        URL service = version.matches("[\\w.-]+") ? parent.getResource("plugins/" + version + "/" + SERVICE) : null;
        if (service == null) throw new IllegalArgumentException("No plugin for minecraft " + version);
        String url = service.toString();
        try {
            // the class loader lives as long as the application
            URL base = URI.create(url.substring(0, url.length() - SERVICE.length())).toURL();
            return ServiceLoader.load(GameClientProvider.class, new PluginClassLoader(base, parent)).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("No plugin for minecraft " + version));
        } catch (MalformedURLException e) {
            throw new UncheckedIOException(e);
        }
    }
}
