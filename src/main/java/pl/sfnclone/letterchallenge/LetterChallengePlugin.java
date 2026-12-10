package pl.sfnclone.letterchallenge;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;

public class LetterChallengePlugin extends JavaPlugin implements TabCompleter {

    private boolean running = false;
    private BukkitTask activeTask;
    private final Random random = new Random();

    // Czasy rundy (w sekundach)
    private static final int FIND_BLOCK_SECONDS = 20;   // 20s na stanięcie na bloku
    private static final int GONE_DURATION_SECONDS = 10; // 10s bloki są zniknięte, potem wracają
    private static final int NEXT_ROUND_DELAY = 30;      // 30s od powrotu bloków do kolejnego losowania
    private static final int CHUNK_RADIUS = 2;           // promień chunków wokół gracza (5x5 chunków)

    // Zapisane bloki do przywrócenia po 10 sekundach
    private final Map<Location, BlockData> savedBlocks = new LinkedHashMap<>();

    // Polskie litery do losowania
    private static final char[] POLISH_LETTERS = {
            'A', 'B', 'C', 'D', 'F', 'G', 'J', 'K', 'L', 'Ł',
            'M', 'N', 'O', 'P', 'R', 'S', 'Ś', 'T', 'W', 'Z', 'Ż'
    };

    private static final Map<Material, String> POLISH_BLOCK_NAMES = new HashMap<>();

    static {
        // Teren i natura
        register("DIRT", "Ziemia");
        register("COARSE_DIRT", "Twarda ziemia");
        register("ROOTED_DIRT", "Zakorzeniona ziemia");
        register("GRASS_BLOCK", "Blok trawy");
        register("SHORT_GRASS", "Trawa");
        register("TALL_GRASS", "Wysoka trawa");
        register("PODZOL", "Bielica");
        register("MYCELIUM", "Grzybnia");
        register("MUD", "Błoto");
        register("CLAY", "Glina");
        register("SAND", "Piasek");
        register("RED_SAND", "Czerwony piasek");
        register("GRAVEL", "Żwir");

        // Kamienie i jaskinie
        register("STONE", "Kamień");
        register("COBBLESTONE", "Bruk");
        register("MOSSY_COBBLESTONE", "Zamszony bruk");
        register("GRANITE", "Granit");
        register("DIORITE", "Dioryt");
        register("ANDESITE", "Andezyt");
        register("DEEPSLATE", "Łupek");
        register("COBBLED_DEEPSLATE", "Brukowany łupek");
        register("TUFF", "Tuf");
        register("CALCITE", "Kalcyt");
        register("DRIPSTONE_BLOCK", "Blok nacieku");
        register("POINTED_DRIPSTONE", "Naciek");
        register("OBSIDIAN", "Obsydian");
        register("CRYING_OBSIDIAN", "Płaczący obsydian");
        register("BEDROCK", "Skała macierzysta");

        // Ciecze i lód
        register("WATER", "Woda");
        register("LAVA", "Lawa");
        register("ICE", "Lód");
        register("PACKED_ICE", "Zbity lód");
        register("BLUE_ICE", "Niebieski lód");
        register("SNOW", "Śnieg");
        register("SNOW_BLOCK", "Blok śniegu");

        // Drewno, deski, liście
        register("OAK_LOG", "Dębowy pień");
        register("SPRUCE_LOG", "Świerkowy pień");
        register("BIRCH_LOG", "Brzozowy pień");
        register("JUNGLE_LOG", "Dżunglowy pień");
        register("ACACIA_LOG", "Akacjowy pień");
        register("DARK_OAK_LOG", "Ciemnodębowy pień");
        register("MANGROVE_LOG", "Namorzynowy pień");
        register("CHERRY_LOG", "Wiśniowy pień");

        register("OAK_PLANKS", "Dębowe deski");
        register("SPRUCE_PLANKS", "Świerkowe deski");
        register("BIRCH_PLANKS", "Brzozowe deski");
        register("JUNGLE_PLANKS", "Dżunglowe deski");
        register("ACACIA_PLANKS", "Akacjowe deski");
        register("DARK_OAK_PLANKS", "Ciemnodębowe deski");
        register("MANGROVE_PLANKS", "Namorzynowe deski");
        register("CHERRY_PLANKS", "Wiśniowe deski");

        register("OAK_LEAVES", "Dębowe liście");
        register("SPRUCE_LEAVES", "Świerkowe liście");
        register("BIRCH_LEAVES", "Brzozowe liście");
        register("JUNGLE_LEAVES", "Dżunglowe liście");
        register("ACACIA_LEAVES", "Akacjowe liście");
        register("DARK_OAK_LEAVES", "Ciemnodębowe liście");
        register("AZALEA_LEAVES", "Liście azalii");

        // Bloki użytkowe i popularne
        register("CRAFTING_TABLE", "Stół rzemieślniczy");
        register("FURNACE", "Piec");
        register("CHEST", "Skrzynia");
        register("LADDER", "Drabina");
        register("TORCH", "Pochodnia");
        register("WALL_TORCH", "Pochodnia");
        register("GLASS", "Szkło");
        register("BRICKS", "Cegły");
        register("BOOKSHELF", "Biblioteczka");
        register("HAY_BLOCK", "Snop siana");
        register("PUMPKIN", "Dynia");
        register("MELON", "Arbuz");
        register("CACTUS", "Kaktus");
        register("SUGAR_CANE", "Trzcina cukrowa");
        register("BAMBOO", "Bambus");
        register("MOSS_BLOCK", "Blok mchu");
        register("FARMLAND", "Pole uprawne");
        register("DIRT_PATH", "Ścieżka");

        // Rudy
        register("COAL_ORE", "Złoże węgla");
        register("DEEPSLATE_COAL_ORE", "Łupkowe złoże węgla");
        register("IRON_ORE", "Złoże żelaza");
        register("DEEPSLATE_IRON_ORE", "Łupkowe złoże żelaza");
        register("COPPER_ORE", "Złoże miedzi");
        register("GOLD_ORE", "Złoże złota");
        register("DIAMOND_ORE", "Złoże diamentu");
        register("DEEPSLATE_DIAMOND_ORE", "Łupkowe złoże diamentu");
        register("EMERALD_ORE", "Złoże szmaragdu");
        register("LAPIS_ORE", "Złoże lazurytu");
        register("REDSTONE_ORE", "Złoże redstone");

        // Nether i End
        register("NETHERRACK", "Netherrack");
        register("SOUL_SAND", "Piasek dusz");
        register("SOUL_SOIL", "Gleba dusz");
        register("BASALT", "Bazalt");
        register("BLACKSTONE", "Czernit");
        register("MAGMA_BLOCK", "Blok magmy");
        register("GLOWSTONE", "Jasnogłaz");
        register("NETHER_BRICKS", "Netherowe cegły");
        register("ANCIENT_DEBRIS", "Pradawne zgliszcza");
        register("END_STONE", "Kamień Endu");

        // Nowości z Minecraft 26.2 (Chaos Cubed)
        register("SULFUR_BLOCK", "Blok siarki");
        register("POTENT_SULFUR", "Stężona siarka");
        register("SULFUR_SPIKE", "Siarkowy kolec");
        register("CINNABAR_BLOCK", "Blok cynobru");
        register("POLISHED_SULFUR", "Wypolerowana siarka");
        register("SULFUR_BRICKS", "Siarkowe cegły");
        register("CHISELED_SULFUR", "Rzeźbiona siarka");
        register("POLISHED_CINNABAR", "Wypolerowany cynober");
        register("CINNABAR_BRICKS", "Cynoberowe cegły");
        register("CHISELED_CINNABAR", "Rzeźbiony cynober");
    }

    private static void register(String materialName, String polishName) {
        Material mat = Material.matchMaterial(materialName);
        if (mat != null) {
            POLISH_BLOCK_NAMES.put(mat, polishName);
        }
    }

    @Override
    public void onEnable() {
        if (getCommand("wyzwanie") != null) {
            getCommand("wyzwanie").setTabCompleter(this);
        }
        getLogger().info("Plugin WyzwanieLiterowe (PL / 26.2) zostal wlaczony!");
    }

    @Override
    public void onDisable() {
        stopChallenge();
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return Arrays.asList("start", "stop", "on", "off", "status");
        }
        return Collections.emptyList();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!command.getName().equalsIgnoreCase("wyzwanie")) {
            return false;
        }

        if (args.length == 0) {
            sender.sendMessage(ChatColor.YELLOW + "Użycie: /wyzwanie <start|stop|on|off|status>");
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);

        if (sub.equals("start") || sub.equals("on")) {
            if (running) {
                sender.sendMessage(ChatColor.RED + "Plugin jest już włączony! Wpisz /wyzwanie stop aby wyłączyć.");
                return true;
            }
            running = true;
            Bukkit.broadcastMessage(ChatColor.GREEN + "" + ChatColor.BOLD + "[Wyzwanie] WŁĄCZONE! Zaczynamy losowanie!");
            startSpinPhase();
            return true;
        }

        if (sub.equals("stop") || sub.equals("off")) {
            if (!running) {
                sender.sendMessage(ChatColor.RED + "Plugin jest już wyłączony.");
                return true;
            }
            stopChallenge();
            Bukkit.broadcastMessage(ChatColor.RED + "" + ChatColor.BOLD + "[Wyzwanie] WYŁĄCZONE!");
            for (Player p : Bukkit.getOnlinePlayers()) {
                p.resetTitle();
            }
            return true;
        }

        if (sub.equals("status")) {
            String stan = running ? (ChatColor.GREEN + "WŁĄCZONY") : (ChatColor.RED + "WYŁĄCZONY");
            sender.sendMessage(ChatColor.YELLOW + "Status pluginu: " + stan);
            return true;
        }

        sender.sendMessage(ChatColor.YELLOW + "Użycie: /wyzwanie <start|stop|on|off|status>");
        return true;
    }

    private void stopChallenge() {
        running = false;
        if (activeTask != null) {
            activeTask.cancel();
            activeTask = null;
        }
        restoreAllBlocks();
    }

    private void startSpinPhase() {
        if (!running) return;

        char chosenLetter = POLISH_LETTERS[random.nextInt(POLISH_LETTERS.length)];

        activeTask = new BukkitRunnable() {
            int ticks = 0;

            @Override
            public void run() {
                if (!running) {
                    cancel();
                    return;
                }

                if (ticks < 15) {
                    char fake = POLISH_LETTERS[random.nextInt(POLISH_LETTERS.length)];
                    for (Player p : Bukkit.getOnlinePlayers()) {
                        p.sendTitle(
                                ChatColor.GOLD + "" + ChatColor.BOLD + fake,
                                ChatColor.GRAY + "Losowanie litery...",
                                0, 5, 0
                        );
                        p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 0.5f, 1.5f);
                    }
                    ticks++;
                } else {
                    cancel();
                    announceExamples(chosenLetter);
                    startFindBlockPhase(chosenLetter);
                }
            }
        }.runTaskTimer(this, 0L, 2L);
    }

    private void announceExamples(char letter) {
        List<String> examples = new ArrayList<>();
        for (String polishName : POLISH_BLOCK_NAMES.values()) {
            if (matchesPolishString(polishName, letter) && !examples.contains(polishName)) {
                examples.add(polishName);
                if (examples.size() >= 4) break;
            }
        }

        String hint = examples.isEmpty() ? "brak podpowiedzi" : String.join(", ", examples);
        Bukkit.broadcastMessage(
                ChatColor.AQUA + "" + ChatColor.BOLD + "Wylosowana litera: " +
                ChatColor.YELLOW + "" + ChatColor.BOLD + letter +
                ChatColor.GRAY + " (np. " + hint + ")"
        );
    }

    private void startFindBlockPhase(char letter) {
        if (!running) return;

        activeTask = new BukkitRunnable() {
            int secondsLeft = FIND_BLOCK_SECONDS;

            @Override
            public void run() {
                if (!running) {
                    cancel();
                    return;
                }

                if (secondsLeft > 0) {
                    for (Player p : Bukkit.getOnlinePlayers()) {
                        p.sendTitle(
                                ChatColor.AQUA + "" + ChatColor.BOLD + letter,
                                ChatColor.YELLOW + "Stań na bloku! Czas: " + secondsLeft + "s",
                                0, 25, 0
                        );
                        if (secondsLeft <= 3) {
                            p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, 1.0f);
                        }
                    }
                    secondsLeft--;
                } else {
                    cancel();
                    removeChunksAndStartRestoreTimer(letter);
                }
            }
        }.runTaskTimer(this, 0L, 20L);
    }

    private void removeChunksAndStartRestoreTimer(char letter) {
        if (!running) return;

        savedBlocks.clear();
        Set<Chunk> processedChunks = new HashSet<>();

        for (Player p : Bukkit.getOnlinePlayers()) {
            p.playSound(p.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 0.8f);

            World world = p.getWorld();
            Chunk centerChunk = p.getLocation().getChunk();
            int cx = centerChunk.getX();
            int cz = centerChunk.getZ();

            for (int dx = -CHUNK_RADIUS; dx <= CHUNK_RADIUS; dx++) {
                for (int dz = -CHUNK_RADIUS; dz <= CHUNK_RADIUS; dz++) {
                    Chunk chunk = world.getChunkAt(cx + dx, cz + dz);
                    if (!processedChunks.add(chunk)) {
                        continue;
                    }
                    clearChunkExceptLetter(chunk, letter);
                }
            }
        }

        activeTask = new BukkitRunnable() {
            int secondsLeft = GONE_DURATION_SECONDS;

            @Override
            public void run() {
                if (!running) {
                    cancel();
                    return;
                }

                if (secondsLeft > 0) {
                    for (Player p : Bukkit.getOnlinePlayers()) {
                        p.sendTitle(
                                ChatColor.RED + "" + ChatColor.BOLD + "Zniknęły!",
                                ChatColor.GRAY + "Bloki wrócą za: " + ChatColor.WHITE + secondsLeft + "s",
                                0, 25, 0
                        );
                    }
                    secondsLeft--;
                } else {
                    cancel();
                    restoreAllBlocks();
                    for (Player p : Bukkit.getOnlinePlayers()) {
                        p.sendTitle(
                                ChatColor.GREEN + "" + ChatColor.BOLD + "Bloki wróciły!",
                                ChatColor.GRAY + "Następne losowanie za 30s",
                                0, 40, 10
                        );
                        p.playSound(p.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.0f);
                    }
                    startCooldownBeforeNextRound();
                }
            }
        }.runTaskTimer(this, 0L, 20L);
    }

    private void clearChunkExceptLetter(Chunk chunk, char letter) {
        World world = chunk.getWorld();
        int minY = world.getMinHeight();
        int maxY = world.getMaxHeight();

        for (int y = maxY - 1; y >= minY; y--) {
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    Block block = chunk.getBlock(x, y, z);
                    Material type = block.getType();

                    if (type.isAir() || type == Material.BEDROCK) {
                        continue;
                    }

                    if (block.getState() instanceof InventoryHolder) {
                        continue;
                    }

                    if (!matchesPolishBlock(type, letter)) {
                        savedBlocks.put(block.getLocation(), block.getBlockData().clone());
                        block.setType(Material.AIR, false);
                    }
                }
            }
        }
    }

    private void restoreAllBlocks() {
        if (savedBlocks.isEmpty()) return;

        List> entries = new ArrayList<>(savedBlocks.entrySet());
        entries.sort(Comparator.comparingInt(e -> e.getKey().getBlockY()));

        for (Map.Entry<Location, BlockData> entry : entries) {
            Block block = entry.getKey().getBlock();
            block.setBlockData(entry.getValue(), false);
        }
        savedBlocks.clear();
    }

    private void startCooldownBeforeNextRound() {
        if (!running) return;

        activeTask = new BukkitRunnable() {
            int secondsLeft = NEXT_ROUND_DELAY;

            @Override
            public void run() {
                if (!running) {
                    cancel();
                    return;
                }

                if (secondsLeft > 0) {
                    secondsLeft--;
                } else {
                    cancel();
                    startSpinPhase();
                }
            }
        }.runTaskTimer(this, 20L, 20L);
    }

    private boolean matchesPolishBlock(Material material, char letter) {
        String polishName = getPolishBlockName(material);
        return matchesPolishString(polishName, letter);
    }

    private String getPolishBlockName(Material material) {
        if (POLISH_BLOCK_NAMES.containsKey(material)) {
            return POLISH_BLOCK_NAMES.get(material);
        }

        String raw = material.name();
        if (raw.endsWith("_WOOL")) return "Wełna";
        if (raw.endsWith("_BED")) return "Łóżko";
        if (raw.endsWith("_DOOR")) return "Drzwi";
        if (raw.endsWith("_TRAPDOOR")) return "Klapa";
        if (raw.endsWith("_FENCE")) return "Płot";
        if (raw.endsWith("_STAIRS")) return "Schody";
        if (raw.endsWith("_SLAB")) return "Płyta";
        if (raw.endsWith("_WALL")) return "Murek";
        if (raw.endsWith("_LOG") || raw.endsWith("_WOOD")) return "Drewno";
        if (raw.endsWith("_PLANKS")) return "Deski";
        if (raw.endsWith("_LEAVES")) return "Liście";
        if (raw.endsWith("_SAPLING")) return "Sadzonka";
        if (raw.endsWith("_CARPET")) return "Dywan";
        if (raw.endsWith("_GLASS") || raw.endsWith("_GLASS_PANE")) return "Szkło";
        if (raw.endsWith("_CONCRETE")) return "Beton";
        if (raw.endsWith("_TERRACOTTA")) return "Terakota";
        if (raw.endsWith("_ORE")) return "Złoże rudy";

        return raw;
    }

    private boolean matchesPolishString(String text, char targetLetter) {
        if (text == null || text.isEmpty()) return false;
        Locale pl = Locale.forLanguageTag("pl-PL");
        String upperText = text.toUpperCase(pl);
        char target = String.valueOf(targetLetter).toUpperCase(pl).charAt(0);

        if (upperText.charAt(0) == target) {
            return true;
        }

        for (String word : upperText.split(" ")) {
            if (!word.isEmpty() && word.charAt(0) == target) {
                return true;
            }
        }
        return false;
    }
}
