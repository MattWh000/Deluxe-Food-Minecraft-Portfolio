package com.deluxefood.ai;

import com.deluxefood.DeluxeFood;
import com.deluxefood.flavor.FlavorProfile;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.resources.ResourceLocation;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

public class FlavorClassifier {
    // Using Hugging Face Router API (2025) - OpenAI-compatible chat completions
    private static final String API_URL = "https://router.huggingface.co/v1/chat/completions";
    private static String apiKey = "";
    private static boolean apiEnabled = false;
    private static final Map<String, FlavorProfile> classificationCache = new HashMap<>();
    private static final Path CACHE_FILE = Paths.get("config", "deluxefood-flavor-cache.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static void initialize() {
        // Load cached classifications from disk
        loadCache();

        // API will be enabled when setApiKey is called with a valid key
        if (apiKey != null && !apiKey.isEmpty()) {
            apiEnabled = true;
            DeluxeFood.LOGGER.info("Hugging Face API key configured for AI flavor classification");
        } else {
            DeluxeFood.LOGGER.info("No API key set for flavor classification, using heuristic fallback");
        }
    }

    public static void setApiKey(String key) {
        if (key != null && !key.isEmpty()) {
            apiKey = key;
            apiEnabled = true;
            DeluxeFood.LOGGER.info("Hugging Face API key configured for AI flavor classification");
        }
    }

    private static void loadCache() {
        try {
            if (Files.exists(CACHE_FILE)) {
                String json = Files.readString(CACHE_FILE, StandardCharsets.UTF_8);
                JsonObject cacheObj = JsonParser.parseString(json).getAsJsonObject();

                for (Map.Entry<String, com.google.gson.JsonElement> entry : cacheObj.entrySet()) {
                    String itemName = entry.getKey();
                    String flavorStr = entry.getValue().getAsString();
                    FlavorProfile flavor = FlavorProfile.valueOf(flavorStr);
                    classificationCache.put(itemName, flavor);
                }

                DeluxeFood.LOGGER.info("Loaded {} cached flavor classifications from disk", classificationCache.size());
            } else {
                DeluxeFood.LOGGER.info("No cached flavor classifications found, will generate on first run");
            }
        } catch (Exception e) {
            DeluxeFood.LOGGER.warn("Failed to load flavor classification cache: {}", e.getMessage());
        }
    }

    private static void saveCache() {
        try {
            // Ensure config directory exists
            Files.createDirectories(CACHE_FILE.getParent());

            // Convert cache to JSON
            JsonObject cacheObj = new JsonObject();
            for (Map.Entry<String, FlavorProfile> entry : classificationCache.entrySet()) {
                cacheObj.addProperty(entry.getKey(), entry.getValue().name());
            }

            // Write to file
            String json = GSON.toJson(cacheObj);
            Files.writeString(CACHE_FILE, json, StandardCharsets.UTF_8);

            DeluxeFood.LOGGER.info("Saved {} flavor classifications to cache", classificationCache.size());
        } catch (Exception e) {
            DeluxeFood.LOGGER.warn("Failed to save flavor classification cache: {}", e.getMessage());
        }
    }

    /**
     * Batch classify all food items with a single API call
     */
    public static Map<String, FlavorProfile> classifyBatch(Map<String, String> itemNamesMap) {
        Map<String, FlavorProfile> results = new HashMap<>();

        // First, check cache for already-classified items
        Map<String, String> uncachedItems = new HashMap<>();
        int cachedCount = 0;

        for (Map.Entry<String, String> entry : itemNamesMap.entrySet()) {
            String key = entry.getKey();
            String itemName = entry.getValue();

            if (classificationCache.containsKey(itemName)) {
                // Use cached classification
                results.put(key, classificationCache.get(itemName));
                cachedCount++;
            } else {
                // Need to classify this one
                uncachedItems.put(key, itemName);
            }
        }

        DeluxeFood.LOGGER.info("Found {} cached classifications, {} items need classification",
                cachedCount, uncachedItems.size());

        // If everything is cached, we're done!
        if (uncachedItems.isEmpty()) {
            DeluxeFood.LOGGER.info("All items already cached, no API call needed!");
            return results;
        }

        if (!apiEnabled || apiKey == null || apiKey.isEmpty()) {
            DeluxeFood.LOGGER.info("AI classification disabled, using heuristics for {} uncached foods", uncachedItems.size());
            for (Map.Entry<String, String> entry : uncachedItems.entrySet()) {
                FlavorProfile flavor = classifyHeuristic(entry.getValue());
                results.put(entry.getKey(), flavor);
                classificationCache.put(entry.getValue(), flavor);
            }
            saveCache();
            return results;
        }

        DeluxeFood.LOGGER.info("Sending batch classification request for {} uncached food items to AI...", uncachedItems.size());

        try {
            // Build batch classification prompt for uncached items only
            StringBuilder prompt = new StringBuilder();
            prompt.append("Classify each food item into exactly ONE flavor category: SWEET, SALTY, UMAMI, BITTER, or SOUR.\n\n");
            prompt.append("Foods to classify:\n");

            int index = 1;
            Map<Integer, String> indexToKey = new HashMap<>();
            for (Map.Entry<String, String> entry : uncachedItems.entrySet()) {
                prompt.append(index).append(". ").append(entry.getValue().replace("_", " ")).append("\n");
                indexToKey.put(index, entry.getKey());
                index++;
            }

            prompt.append("\nRespond with ONLY the classifications in this exact format (one per line):\n");
            prompt.append("1: CATEGORY\n2: CATEGORY\n...\n");
            prompt.append("Use ONLY these categories: SWEET, SALTY, UMAMI, BITTER, SOUR");

            String response = callHuggingFaceAPI(prompt.toString(), uncachedItems.size() * 2);

            if (response != null && !response.isEmpty()) {
                // Parse response line by line
                String[] lines = response.split("\n");
                int successCount = 0;

                for (String line : lines) {
                    line = line.trim();
                    if (line.isEmpty()) continue;

                    // Parse format: "1: SWEET" or "1. SWEET" or "1 SWEET"
                    String[] parts = line.split("[:.\\s]+", 2);
                    if (parts.length == 2) {
                        try {
                            int itemIndex = Integer.parseInt(parts[0].trim());
                            String category = parts[1].trim().toUpperCase();

                            String itemKey = indexToKey.get(itemIndex);
                            if (itemKey != null) {
                                FlavorProfile flavor = parseFlavor(category);
                                if (flavor != null) {
                                    results.put(itemKey, flavor);
                                    classificationCache.put(uncachedItems.get(itemKey), flavor);
                                    successCount++;
                                }
                            }
                        } catch (NumberFormatException e) {
                            // Skip malformed lines
                        }
                    }
                }

                DeluxeFood.LOGGER.info("AI successfully classified {}/{} foods", successCount, uncachedItems.size());
            }
        } catch (Exception e) {
            DeluxeFood.LOGGER.warn("Batch AI classification failed: {}", e.getMessage());
        }

        // Fill in any missing classifications with heuristics
        for (Map.Entry<String, String> entry : uncachedItems.entrySet()) {
            if (!results.containsKey(entry.getKey())) {
                FlavorProfile flavor = classifyHeuristic(entry.getValue());
                results.put(entry.getKey(), flavor);
                classificationCache.put(entry.getValue(), flavor);
            }
        }

        // Save the updated cache to disk
        saveCache();

        return results;
    }

    public static FlavorProfile classifyFood(ResourceLocation itemId, String itemName) {
        // Check cache first
        if (classificationCache.containsKey(itemName)) {
            return classificationCache.get(itemName);
        }

        // Fall back to heuristic (batch classification should have already been done)
        return classifyHeuristic(itemName);
    }

    private static FlavorProfile parseFlavor(String category) {
        if (category.contains("SWEET")) return FlavorProfile.SWEET;
        if (category.contains("SALTY")) return FlavorProfile.SALTY;
        if (category.contains("UMAMI")) return FlavorProfile.UMAMI;
        if (category.contains("BITTER")) return FlavorProfile.BITTER;
        if (category.contains("SOUR")) return FlavorProfile.SOUR;
        return null;
    }

    private static String callHuggingFaceAPI(String userMessage, int maxTokens) {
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
            conn.setReadTimeout(60000); // Longer timeout for batch processing

            // Create OpenAI-compatible chat completion request
            JsonObject requestBody = new JsonObject();
            requestBody.addProperty("model", "meta-llama/Llama-3.2-3B-Instruct");

            // Create messages array
            JsonArray messages = new JsonArray();
            JsonObject messageObj = new JsonObject();
            messageObj.addProperty("role", "user");
            messageObj.addProperty("content", userMessage);
            messages.add(messageObj);

            requestBody.add("messages", messages);
            requestBody.addProperty("max_tokens", maxTokens);
            requestBody.addProperty("temperature", 0.3);

            // Send request
            try (OutputStream os = conn.getOutputStream()) {
                byte[] input = requestBody.toString().getBytes(StandardCharsets.UTF_8);
                os.write(input, 0, input.length);
            }

            // Read response
            int responseCode = conn.getResponseCode();
            if (responseCode == 200) {
                String responseBody = readStream(conn.getInputStream());

                // Parse OpenAI-compatible chat completion response
                try {
                    JsonObject jsonResponse = JsonParser.parseString(responseBody).getAsJsonObject();
                    if (jsonResponse.has("choices")) {
                        JsonArray choices = jsonResponse.getAsJsonArray("choices");
                        if (choices.size() > 0) {
                            JsonObject firstChoice = choices.get(0).getAsJsonObject();
                            if (firstChoice.has("message")) {
                                JsonObject message = firstChoice.getAsJsonObject("message");
                                if (message.has("content")) {
                                    return message.get("content").getAsString();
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
                } catch (Exception ignored) {}
                DeluxeFood.LOGGER.warn("API returned error code: {} - {}", responseCode, errorBody);
            }
        } catch (IOException e) {
            DeluxeFood.LOGGER.warn("Error calling Hugging Face API for batch classification: {}", e.getMessage());
        } catch (Exception e) {
            DeluxeFood.LOGGER.error("Unexpected error in AI batch classification", e);
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }

        return null;
    }

    private static String readStream(java.io.InputStream stream) throws IOException {
        if (stream == null) return "";
        StringBuilder result = new StringBuilder();
        byte[] buffer = new byte[1024];
        int length;
        while ((length = stream.read(buffer)) != -1) {
            result.append(new String(buffer, 0, length, StandardCharsets.UTF_8));
        }
        return result.toString();
    }

    private static FlavorProfile classifyHeuristic(String itemName) {
        String lowerName = itemName.toLowerCase();

        // Bitter keywords - check FIRST for negative/spoiled/poisonous items
        if (lowerName.contains("rotten") || lowerName.contains("spoiled") || lowerName.contains("fermented") ||
            lowerName.contains("bitter") || lowerName.contains("chorus") || lowerName.contains("spider") ||
            lowerName.contains("poison") || lowerName.contains("suspicious") || lowerName.contains("pufferfish") ||
            lowerName.contains("eye") || lowerName.contains("wart")) {
            return FlavorProfile.BITTER;
        }

        // Umami keywords (savory, meaty) - check before sweet to avoid "golden" conflict
        if (lowerName.contains("beef") || lowerName.contains("chicken") || lowerName.contains("mutton") ||
            lowerName.contains("rabbit") || lowerName.contains("stew") || lowerName.contains("soup") ||
            lowerName.contains("mushroom") || lowerName.contains("potato") || lowerName.contains("salmon") ||
            lowerName.contains("cooked") || lowerName.contains("baked") || lowerName.contains("bread")) {
            return FlavorProfile.UMAMI;
        }

        // Salty keywords
        if (lowerName.contains("salt") || lowerName.contains("pork") || lowerName.contains("bacon") ||
            lowerName.contains("dried") || lowerName.contains("kelp") || lowerName.contains("cod") ||
            lowerName.contains("tropical") || lowerName.contains("fish")) {
            return FlavorProfile.SALTY;
        }

        // Sour keywords
        if (lowerName.contains("lemon") || lowerName.contains("lime") || lowerName.contains("sour") ||
            lowerName.contains("pickle") || lowerName.contains("vinegar") || lowerName.contains("glow")) {
            return FlavorProfile.SOUR;
        }

        // Sweet keywords - checked last
        if (lowerName.contains("cake") || lowerName.contains("cookie") || lowerName.contains("sweet") ||
            lowerName.contains("sugar") || lowerName.contains("honey") || lowerName.contains("berry") ||
            lowerName.contains("apple") || lowerName.contains("melon") || lowerName.contains("carrot") ||
            lowerName.contains("chocolate") || lowerName.contains("golden") || lowerName.contains("pumpkin") ||
            lowerName.contains("beetroot")) {
            return FlavorProfile.SWEET;
        }

        // Default to umami for unknown foods (most Minecraft foods are savory)
        return FlavorProfile.UMAMI;
    }

    public static void shutdown() {
        // No cleanup needed for API-based classification
    }
}
