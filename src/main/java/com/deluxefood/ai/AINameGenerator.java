package com.deluxefood.ai;

import com.deluxefood.DeluxeFood;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public class AINameGenerator {
    // Using Hugging Face Router API (2025) - OpenAI-compatible chat completions
    // The old api-inference.huggingface.co endpoint is deprecated as of 2025
    private static final String API_URL = "https://router.huggingface.co/v1/chat/completions";
    private static String apiKey = "";
    private static final Map<String, String> dishNameCache = new HashMap<>();
    private static final Path CACHE_FILE = Paths.get("config", "deluxefood-dishname-cache.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static void setApiKey(String key) {
        if (key != null && !key.isEmpty()) {
            apiKey = key;
        }
    }

    public static void initialize() {
        loadCache();
    }

    private static void loadCache() {
        try {
            if (Files.exists(CACHE_FILE)) {
                String json = Files.readString(CACHE_FILE, StandardCharsets.UTF_8);
                JsonObject cacheObj = JsonParser.parseString(json).getAsJsonObject();

                for (Map.Entry<String, com.google.gson.JsonElement> entry : cacheObj.entrySet()) {
                    String key = entry.getKey();
                    String dishName = entry.getValue().getAsString();
                    dishNameCache.put(key, dishName);
                }

                DeluxeFood.LOGGER.info("Loaded {} cached dish names from disk", dishNameCache.size());
            } else {
                DeluxeFood.LOGGER.info("No cached dish names found");
            }
        } catch (Exception e) {
            DeluxeFood.LOGGER.warn("Failed to load dish name cache: {}", e.getMessage());
        }
    }

    private static void saveCache() {
        try {
            // Ensure config directory exists
            Files.createDirectories(CACHE_FILE.getParent());

            // Convert cache to JSON
            JsonObject cacheObj = new JsonObject();
            for (Map.Entry<String, String> entry : dishNameCache.entrySet()) {
                cacheObj.addProperty(entry.getKey(), entry.getValue());
            }

            // Write to file
            String json = GSON.toJson(cacheObj);
            Files.writeString(CACHE_FILE, json, StandardCharsets.UTF_8);

            DeluxeFood.LOGGER.debug("Saved {} dish names to cache", dishNameCache.size());
        } catch (Exception e) {
            DeluxeFood.LOGGER.warn("Failed to save dish name cache: {}", e.getMessage());
        }
    }

    private static String getCacheKey(String[] ingredientNames) {
        // Sort ingredients to ensure consistent cache keys
        String[] sorted = Arrays.copyOf(ingredientNames, ingredientNames.length);
        Arrays.sort(sorted);
        return String.join("+", sorted);
    }

    public static CompletableFuture<String> generateDishName(String[] ingredientNames, String[] flavorProfiles) {
        return CompletableFuture.supplyAsync(() -> {
            // Check cache first
            String cacheKey = getCacheKey(ingredientNames);
            if (dishNameCache.containsKey(cacheKey)) {
                String cachedName = dishNameCache.get(cacheKey);
                DeluxeFood.LOGGER.info("Using cached dish name for {}: {}", cacheKey, cachedName);
                return cachedName;
            }

            if (apiKey == null || apiKey.isEmpty()) {
                DeluxeFood.LOGGER.debug("No API key set for name generation, using fallback");
                return null;
            }

            try {
                // Build ingredient list
                StringBuilder ingredients = new StringBuilder();
                for (int i = 0; i < ingredientNames.length; i++) {
                    if (i > 0) ingredients.append(", ");
                    ingredients.append(ingredientNames[i]);
                }

                // Build flavor list
                StringBuilder flavors = new StringBuilder();
                for (int i = 0; i < flavorProfiles.length; i++) {
                    if (i > 0) flavors.append(", ");
                    flavors.append(flavorProfiles[i].toLowerCase());
                }

                // Create user message for chat completion
                String userMessage = String.format(
                    "Create a creative 2-4 word dish name for food made from: %s. Reply with ONLY the dish name, nothing else.",
                    ingredients.toString()
                );

                DeluxeFood.LOGGER.info("Requesting AI name generation for ingredients: {}", ingredients);

                String response = callHuggingFaceAPI(userMessage);
                if (response != null && !response.isEmpty()) {
                    String cleanedName = cleanDishName(response);
                    if (cleanedName != null && !cleanedName.isEmpty()) {
                        DeluxeFood.LOGGER.info("AI generated dish name: {}", cleanedName);
                        // Cache the generated name
                        dishNameCache.put(cacheKey, cleanedName);
                        saveCache();
                        return cleanedName;
                    }
                }
            } catch (Exception e) {
                DeluxeFood.LOGGER.warn("Failed to generate AI dish name: {}", e.getMessage());
            }

            return null;
        });
    }

    private static String callHuggingFaceAPI(String userMessage) {
        HttpURLConnection conn = null;
        try {
            // Create connection using URI to avoid deprecation warning
            URI uri = URI.create(API_URL);
            conn = (HttpURLConnection) uri.toURL().openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Authorization", "Bearer " + apiKey);
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            conn.setDoOutput(true);
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(30000);

            // Create OpenAI-compatible chat completion request
            JsonObject requestBody = new JsonObject();
            requestBody.addProperty("model", "meta-llama/Llama-3.2-3B-Instruct");

            // Create messages array
            JsonArray messages = new JsonArray();
            JsonObject message = new JsonObject();
            message.addProperty("role", "user");
            message.addProperty("content", userMessage);
            messages.add(message);

            requestBody.add("messages", messages);
            requestBody.addProperty("max_tokens", 20);
            requestBody.addProperty("temperature", 0.7);

            // Send request
            try (OutputStream os = conn.getOutputStream()) {
                byte[] input = requestBody.toString().getBytes(StandardCharsets.UTF_8);
                os.write(input, 0, input.length);
            }

            // Read response
            int responseCode = conn.getResponseCode();
            if (responseCode == 200) {
                String responseBody = readStream(conn.getInputStream());
                DeluxeFood.LOGGER.debug("API response: {}", responseBody);

                // Parse OpenAI-compatible chat completion response
                try {
                    JsonObject jsonResponse = JsonParser.parseString(responseBody).getAsJsonObject();
                    if (jsonResponse.has("choices")) {
                        JsonArray choices = jsonResponse.getAsJsonArray("choices");
                        if (choices.size() > 0) {
                            JsonObject firstChoice = choices.get(0).getAsJsonObject();
                            if (firstChoice.has("message")) {
                                JsonObject messageObj = firstChoice.getAsJsonObject("message");
                                if (messageObj.has("content")) {
                                    return messageObj.get("content").getAsString();
                                }
                            }
                        }
                    }
                } catch (Exception parseEx) {
                    DeluxeFood.LOGGER.warn("Failed to parse API response: {}", parseEx.getMessage());
                }
            } else {
                String errorBody = "";
                try {
                    errorBody = readStream(conn.getErrorStream());
                } catch (Exception ignored) {
                }
                DeluxeFood.LOGGER.warn("API returned error code: {} - {}", responseCode, errorBody);
            }
        } catch (IOException e) {
            DeluxeFood.LOGGER.warn("Error calling Hugging Face API: {}", e.getMessage());
        } catch (Exception e) {
            DeluxeFood.LOGGER.error("Unexpected error in AI name generation", e);
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }

        return null;
    }

    private static String readStream(InputStream stream) throws IOException {
        if (stream == null) return "";
        StringBuilder result = new StringBuilder();
        byte[] buffer = new byte[1024];
        int length;
        while ((length = stream.read(buffer)) != -1) {
            result.append(new String(buffer, 0, length, StandardCharsets.UTF_8));
        }
        return result.toString();
    }

    private static String cleanDishName(String rawName) {
        if (rawName == null || rawName.isEmpty()) {
            return null;
        }

        // Remove quotes
        String cleaned = rawName.replaceAll("[\"']", "");

        // Remove common unwanted phrases and patterns
        cleaned = cleaned.replaceAll("(?i)(dish name|:|\\r)", "");

        // Take only the first line (GPT-2 might generate multiple lines)
        int newlineIndex = cleaned.indexOf('\n');
        if (newlineIndex > 0) {
            cleaned = cleaned.substring(0, newlineIndex);
        }

        // Trim whitespace
        cleaned = cleaned.trim();

        // If it's too long (more than 50 characters), take first part before comma or period
        if (cleaned.length() > 50) {
            int firstPeriod = cleaned.indexOf('.');
            int firstComma = cleaned.indexOf(',');
            int cutoff = -1;

            if (firstPeriod > 0 && firstPeriod < 50) {
                cutoff = firstPeriod;
            }
            if (firstComma > 0 && firstComma < 50 && (cutoff == -1 || firstComma < cutoff)) {
                cutoff = firstComma;
            }

            if (cutoff > 0) {
                cleaned = cleaned.substring(0, cutoff);
            } else {
                // Find last space before 50 chars
                int lastSpace = cleaned.lastIndexOf(' ', 50);
                if (lastSpace > 0) {
                    cleaned = cleaned.substring(0, lastSpace);
                } else {
                    cleaned = cleaned.substring(0, 50);
                }
            }
        }

        // Remove trailing punctuation
        cleaned = cleaned.replaceAll("[.,;!?]+$", "");

        // Trim whitespace again
        cleaned = cleaned.trim();

        // Ensure first letter is capitalized
        if (cleaned.length() > 0) {
            cleaned = cleaned.substring(0, 1).toUpperCase() + cleaned.substring(1);
        }

        return cleaned.isEmpty() ? null : cleaned;
    }
}
