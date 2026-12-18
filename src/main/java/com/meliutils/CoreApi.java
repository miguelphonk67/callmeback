package com.meliutils;

import java.lang.reflect.Method;

/** Comprueba que MeliCore este cargado. Si MeliCore no esta, devuelve false (falla cerrado). */
public class CoreApi {
    private static Method method;

    public static boolean ok() {
        try {
            if (method == null) method = Class.forName("com.melicore.MeliCore").getMethod("isLoaded");
            return (boolean) method.invoke(null);
        } catch (Throwable t) {
            return false;
        }
    }
}
