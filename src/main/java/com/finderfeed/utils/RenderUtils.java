package com.finderfeed.utils;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.FileReader;

public class RenderUtils {

    public static String readFileFromResources(String resource){
        ClassLoader classLoader = RenderUtils.class.getClassLoader();
        try{
            var res = classLoader.getResourceAsStream(resource);
            return new String(res.readAllBytes());
        }catch (Exception e){
            throw new RuntimeException(e);

        }
    }

    public static byte[] readFile(String resource){
        ClassLoader classLoader = RenderUtils.class.getClassLoader();
        try{
            var res = classLoader.getResourceAsStream(resource);
            return res.readAllBytes();
        }catch (Exception e){
            throw new RuntimeException(e);

        }
    }

}
