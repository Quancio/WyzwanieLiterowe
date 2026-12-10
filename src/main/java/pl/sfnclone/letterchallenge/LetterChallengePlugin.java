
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
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;

public class LetterChallengePlugin extends JavaPlugin implements TabCompleter {

    private boolean running = false;
    private BukkitTask activeTask;
    private final Random random = new Random();

    // Dokładne czasy z Twojego opisu (w sekundach)
    private static final int FIND_BLOCK_SECONDS = 20;   // 20s na stanięcie na bloku
    private static final int GONE_DURATION_SECONDS = 10; // 10s bloki są zniknięte, potem wracają
    private static final int NEXT_ROUND_DELAY = 30;      // 30s od powrotu bloków do kolejnego losowania
    private static final int CHUNK_RADIUS = 2;           // promień chunków wokół gracza (2 = siatka 5x5 chunków = 80x80 kratek)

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
        POLISH_BLOCK_NAMES.put(Material.DIRT, "Ziemia");
        POLISH_BLOCK_NAMES.put(Material.COARSE_DIRT, "Twarda ziemia");
        POLISH_BLOCK_NAMES.put(Material.ROOTED_DIRT, "Zakorzeniona ziemia");
        POLISH_BLOCK_NAMES.put(Material.GRASS_BLOCK, "Blok trawy");
        POLISH_BLOCK_NAMES.put(Material.SHORT_GRASS, "Trawa");
        POLISH_BLOCK_NAMES.put(Material.TALL_GRASS, "Wysoka trawa");
        POLISH_BLOCK_NAMES.put(Material.PODZOL, "Bielica");
        POLISH_BLOCK_NAMES.put(Material.MYCELIUM, "Grzybnia");
        POLISH_BLOCK_NAMES.put(Material.MUD, "Błoto");
        POLISH_BLOCK_NAMES.put(Material.CLAY, "Glina");
        POLISH_BLOCK_NAMES.put(Material.SAND, "Piasek");
        POLISH_BLOCK_NAMES.put(Material.RED_SAND, "Czerwony piasek");
        POLISH_BLOCK_NAMES.put(Material.GRAVEL, "Żwir");

        // Kamienie i jaskinie
        POLISH_BLOCK_NAMES.put(Material.STONE, "Kamień");
        POLISH_BLOCK_NAMES.put(Material.COBBLESTONE, "Bruk");
        POLISH_BLOCK_NAMES.put(Material.MOSSY_COBBLESTONE, "Zamszony bruk");
        POLISH_BLOCK_NAMES.put(Material.GRANITE, "Granit");
        POLISH_BLOCK_NAMES.put(Material.DIORITE, "Dioryt");
        POLISH_BLOCK_NAMES.put(Material.ANDESITE, "Andezyt");
        POLISH_BLOCK_NAMES.put(Material.DEEPSLATE, "Łupek");
        POLISH_BLOCK_NAMES.put(Material.COBBLED_DEEPSLATE, "Brukowany łupek");
        POLISH_BLOCK_NAMES.put(Material.TUFF, "Tuf");
        POLISH_BLOCK_NAMES.put(Material.CALCITE, "Kalcyt");
        POLISH_BLOCK_NAMES.put(Material.DRIPSTONE_BLOCK, "Blok nacieku");
        POLISH_BLOCK_NAMES.put(Material.POINTED_DRIPSTONE, "Naciek");
        POLISH_BLOCK_NAMES.put(Material.OBSIDIAN, "Obsydian");
        POLISH_BLOCK_NAMES.put(Material.CRYING_OBSIDIAN, "Płaczący obsydian");
        POLISH_BLOCK_NAMES.put(Material.BEDROCK, "Skała macierzysta");

        // Ciecze i lód
        POLISH_BLOCK_NAMES.put(Material.WATER, "Woda");
        POLISH_BLOCK_NAMES.put(Material.LAVA, "Lawa");
        POLISH_BLOCK_NAMES.put(Material.ICE, "Lód");
        POLISH_BLOCK_NAMES.put(Material.PACKED_ICE, "Zbity lód");
        POLISH_BLOCK_NAMES.put(Material.BLUE_ICE, "Niebieski lód");
        POLISH_BLOCK_NAMES.put(Material.SNOW, "Śnieg");
        POLISH_BLOCK_NAMES.put(Material.SNOW_BLOCK, "Blok śniegu");

        // Drewno, deski, liście
        POLISH_BLOCK_NAMES.put(Material.OAK_LOG, "Dębowy pień");
        POLISH_BLOCK_NAMES.put(Material.SPRUCE_LOG, "Świerkowy pień");
        POLISH_BLOCK_NAMES.put(Material.BIRCH_LOG, "Brzozowy pień");
        POLISH_BLOCK_NAMES.put(Material.JUNGLE_LOG, "Dżunglowy pień");
        POLISH_BLOCK_NAMES.put(Material.ACACIA_LOG, "Akacjowy pień");
        POLISH_BLOCK_NAMES.put(Material.DARK_OAK_LOG, "Ciemnodębowy pień");
        POLISH_BLOCK_NAMES.put(Material.MANGROVE_LOG, "Namorzynowy pień");
        POLISH_BLOCK_NAMES.put(Material.CHERRY_LOG, "Wiśniowy pień");

        POLISH_BLOCK_NAMES.put(Material.OAK_PLANKS, "Dębowe deski");
        POLISH_BLOCK_NAMES.put(Material.SPRUCE_PLANKS, "Świerkowe deski");
        POLISH_BLOCK_NAMES.put(Material.BIRCH_PLANKS, "Brzozowe deski");
        POLISH_BLOCK_NAMES.put(Material.JUNGLE_PLANKS, "Dżunglowe deski");
        POLISH_BLOCK_NAMES.put(Material.ACACIA_PLANKS, "Akacjowe deski");
        POLISH_BLOCK_NAMES.put(Material.DARK_OAK_PLANKS, "Ciemnodębowe deski");
        POLISH_BLOCK_NAMES.put(Material.MANGROVE_PLANKS, "Namorzynowe deski");
        POLISH_BLOCK_NAMES.put(Material.CHERRY_PLANKS, "Wiśniowe deski");

        POLISH_BLOCK_NAMES.put(Material.OAK_LEAVES, "Dębowe liście");
        POLISH_BLOCK_NAMES.put(Material.SPRUCE_LEAVES, "Świerkowe liście");
        POLISH_BLOCK_NAMES.put(Material.BIRCH_LEAVES, "Brzozowe liście");
        POLISH_BLOCK_NAMES.put(Material.JUNGLE_LEAVES, "Dżunglowe liście");
        POLISH_BLOCK_NAMES.put(Material.ACACIA_LEAVES, "Akacjowe liście");
        POLISH_BLOCK_NAMES.put(Material.DARK_OAK_LEAVES, "Ciemnodębowe liście");
        POLISH_BLOCK_NAMES.put(Material.AZALEA_LEAVES, "Liście azalii");

        // Bloki użytkowe i popularne
        POLISH_BLOCK_NAMES.put(Material.CRAFTING_TABLE, "Stół rzemieślniczy");
        POLISH_BLOCK_NAMES.put(Material.FURNACE, "Piec");
        POLISH_BLOCK_NAMES.put(Material.CHEST, "Skrzynia");
        POLISH_BLOCK_NAMES.put(Material.LADDER, "Drabina");
        POLISH_BLOCK_NAMES.put(Material.TORCH, "Pochodnia");
        POLISH_BLOCK_NAMES.put(Material.WALL_TORCH, "Pochodnia");
        POLISH_BLOCK_NAMES.put(Material.GLASS, "Szkło");
        POLISH_BLOCK_NAMES.put(Material.BRICKS, "Cegły");
        POLISH_BLOCK_NAMES.put(Material.BOOKSHELF, "Biblioteczka");
        POLISH_BLOCK_NAMES.put(Material.HAY_BLOCK, "Snop siana");
        POLISH_BLOCK_NAMES.put(Material.PUMPKIN, "Dynia");
        POLISH_BLOCK_NAMES.put(Material.MELON, "Arbuz");
        POLISH_BLOCK_NAMES.put(Material.CACTUS, "Kaktus");
        POLISH_BLOCK_NAMES.put(Material.SUGAR_CANE, "Trzcina cukrowa");
        POLISH_BLOCK_NAMES.put(Material.BAMBOO, "Bambus");
        POLISH_BLOCK_NAMES.put(Material.MOSS_BLOCK, "Blok mchu");
        POLISH_BLOCK_NAMES.put(Material.FARMLAND, "Pole uprawne");
        POLISH_BLOCK_NAMES.put(Material.DIRT_PATH, "Ścieżka");

        // Rudy
        POLISH_BLOCK_NAMES.put(Material.COAL_ORE, "Złoże węgla");
        POLISH_BLOCK_NAMES.put(Material.DEEPSLATE_COAL_ORE, "Łupkowe złoże węgla");
        POLISH_BLOCK_NAMES.put(Material.IRON_ORE, "Złoże żelaza");
        POLISH_BLOCK_NAMES.put(Material.DEEPSLATE_IRON_ORE, "Łupkowe złoże żelaza");
        POLISH_BLOCK_NAMES.put(Material.COPPER_ORE, "Złoże miedzi");
        POLISH_BLOCK_NAMES.put(Material.GOLD_ORE, "Złoże złota");
        POLISH_BLOCK_NAMES.put(Material.DIAMOND_ORE, "Złoże diamentu");
        POLISH_BLOCK_NAMES.put(Material.DEEPSLATE_DIAMOND_ORE, "Łupkowe złoże diamentu");
        POLISH_BLOCK_NAMES.put(Material.EMERALD_ORE, "Złoże szmaragdu");
        POLISH_BLOCK_NAMES.put(Material.LAPIS_ORE, "Złoże lazurytu");
        POLISH_BLOCK_NAMES.put(Material.REDSTONE_ORE, "Złoże redstone");

        // Nether i End
        POLISH_BLOCK_NAMES.put(Material.NETHERRACK, "Netherrack");
        POLISH_BLOCK_NAMES.put(Material.SOUL_SAND, "Piasek dusz");
        POLISH_BLOCK_NAMES.put(Material.SOUL_SOIL, "Gleba dusz");
        POLISH_BLOCK_NAMES.put(Material.BASALT, "Bazalt");
        POLISH_BLOCK_NAMES.put(Material.BLACKSTONE, "Czernit");
        POLISH_BLOCK_NAMES.put(Material.MAGMA_BLOCK, "Blok magmy");
        POLISH_BLOCK_NAMES.put(Material.GLOWSTONE, "Jasnogłaz");
        POLISH_BLOCK_NAMES.put(Material.NETHER_BRICKS, "Netherowe cegły");
        POLISH_BLOCK_NAMES.put(Material.ANCIENT_DEBRIS, "Pradawne zgliszcza");
        POLISH_BLOCK_NAMES.put(Material.END_STONE, "Kamień Endu");

        // Nowości z Minecraft 26.2 (Chaos Cubed)
        registerOptional("SULFUR_BLOCK", "Blok siarki");
        registerOptional("POTENT_SULFUR", "Stężona siarka");
        registerOptional("SULFUR_SPIKE", "Siarkowy kolec");
        registerOptional("CINNABAR_BLOCK", "Blok cynobru");
        registerOptional("POLISHED_SULFUR", "Wypolerowana siarka");
        registerOptional("SULFUR_BRICKS", "Siarkowe cegły");
        registerOptional("CHISELED_SULFUR", "Rzeźbiona siarka");
        registerOptional("POLISHED_CINNABAR", "Wypolerowany cynober");
        registerOptional("CINNABAR_BRICKS", "Cynoberowe cegły");
        registerOptional("CHISELED_CINNABAR", "Rzeźbiony cynober");
    }

    private static void registerOptional(String materialName, String polishName) {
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
            startSpinPhase(); // Od razu zaczyna się losowanie litery po włączeniu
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
        // Jeśli wyłączysz plugin w trakcie gdy bloki są zniknięte, od razu je przywraca
        restoreAllBlocks();
    }

    // FAZA 1: Losowanie litery na ekranie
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

    // FAZA 2: 20 sekund na stanięcie na bloku na wylosowaną literę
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

    // FAZA 3: Znikają bloki w chunkach (oprócz tej litery) i odliczamy 10s do ich powrotu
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
                        continue; // Ten chunk był już przetworzony dla innego gracza
                    }
                    clearChunkExceptLetter(chunk, letter);
                }
            }
        }

        // Odliczanie 10 sekund, po których wszystkie bloki wracają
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

        // Usuwamy od góry do dołu, żeby uniknąć zbędnej fizyki spadania
        for (int y = maxY - 1; y >= minY; y--) {
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    Block block = chunk.getBlock(x, y, z);
                    Material type = block.getType();

                    if (type.isAir() || type == Material.BEDROCK) {
                        continue;
                    }

                    // Nie ruszamy skrzyń/pieców z ekwipunkiem, żeby nie stracić itemów przy przywracaniu
                    if (block.getState() instanceof org.bukkit.inventory.InventoryHolder) {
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

        // Przywracamy od dołu do góry, żeby pochodnie, trawa czy piasek miały na czym stać
        List> entries = new ArrayList<>(savedBlocks.entrySet());
        entries.sort(Comparator.comparingInt(e -> e.getKey().getBlockY()));

        for (Map.Entry<Location, BlockData> entry : entries) {
            Block block = entry.getKey().getBlock();
            block.setBlockData(entry.getValue(), false);
        }
        savedBlocks.clear();
    }

    // FAZA 4: 30 sekund przerwy od powrotu bloków do kolejnego losowania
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
                    startSpinPhase(); // Znowu zaczyna się losowanie!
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
