package org.unitedlands.dungeons.utils;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.bukkit.Location;
import org.bukkit.util.BoundingBox;
import org.unitedlands.dungeons.utils.serializers.BoundingBoxDeserializer;
import org.unitedlands.dungeons.utils.serializers.BoundingBoxSerializer;
import org.unitedlands.dungeons.utils.serializers.LocationDeserializer;
import org.unitedlands.dungeons.utils.serializers.LocationSerializer;

public class JsonUtils {

    private static final Gson gson = new GsonBuilder()
            .setPrettyPrinting()
            .excludeFieldsWithoutExposeAnnotation()
            .registerTypeAdapter(Location.class, new LocationSerializer())
            .registerTypeAdapter(Location.class, new LocationDeserializer())
            .registerTypeAdapter(BoundingBox.class, new BoundingBoxSerializer())
            .registerTypeAdapter(BoundingBox.class, new BoundingBoxDeserializer())
            .create();

    public static String toJson(Object obj) {
        return gson.toJson(obj);
    }

    public static <T> T loadObjectFromFile(File file, Class<T> clazz) throws IOException {
        try (FileReader reader = new FileReader(file, StandardCharsets.UTF_8)) {
            return gson.fromJson(reader, clazz);
        }
    }

    public static String describe(Exception ex) {
        return ex.getClass().getSimpleName() + (ex.getMessage() != null ? ": " + ex.getMessage() : "");
    }
}
