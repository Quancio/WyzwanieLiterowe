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
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

public class LetterChallengePlugin extends JavaPlugin implements CommandExecutor, TabCompleter {

    private enum Phase {
        STOPPED,
        DRAWING,
        COUNTDOWN,
        REMOVED_BLOCKS,
        BREAK_TIME
    }

    private record SavedBlock(Location location, BlockData blockData) {}

    private static final List<String> POLISH_LETTERS = List.of(
            "A", "Ą", "B", "C", "Ć", "D", "E", "Ę", "F", "G", "H", "I",
            "J", "K", "L", "Ł", "M", "N", "Ń", "O", "Ó", "P", "R", "S",
            "Ś", "T", "U", "W", "Y", "Z", "Ź", "Ż"
    );

    private static final Map<Material, String> POLISH_BLOCK_NAMES = new EnumMap<>(Material.class);

    static {
        registerBlock(Material.ACACIA_PLANKS, "Akacjowe deski");
        registerBlock(Material.ACACIA_LOG, "Akacjowy pień");
        registerBlock(Material.AMETHYST_BLOCK, "Blok ametystu");
        registerBlock(Material.ANDESITE, "Andezyt");
        registerBlock(Material.BAMBOO_BLOCK, "Blok bambusa");
        registerBlock(Material.BASALT, "Bazalt");
        registerBlock(Material.BIRCH_PLANKS, "Brzozowe deski");
        registerBlock(Material.BIRCH_LOG, "Brzozowy pień");
        registerBlock(Material.BLACKSTONE, "Czernit");
        registerBlock(Material.BLUE_WOOL, "Błękitna wełna");
        registerBlock(Material.BRICKS, "Cegły");
        registerBlock(Material.CALCITE, "Kalcyt");
        registerBlock(Material.CHERRY_PLANKS, "Wiśniowe deski");
        registerBlock(Material.CHERRY_LOG, "Wiśniowy pień");
        registerBlock(Material.CLAY, "Glina");
        registerBlock(Material.COAL_BLOCK, "Blok węgla");
        registerBlock(Material.COBBLESTONE, "Bruk");
        registerBlock(Material.COPPER_BLOCK, "Blok miedzi");
        registerBlock(Material.CYAN_WOOL, "Cyjanowa wełna");
        registerBlock(Material.DARK_OAK_PLANKS, "Ciemnodębowe deski");
        registerBlock(Material.DARK_OAK_LOG, "Ciemnodębowy pień");
        registerBlock(Material.DEEPSLATE, "Łupek głębinowy");
        registerBlock(Material.DIAMOND_BLOCK, "Blok diamentu");
        registerBlock(Material.DIORITE, "Dioryt");
        registerBlock(Material.DIRT, "Ziemia");
        registerBlock(Material.EMERALD_BLOCK, "Blok szmaragdu");
        registerBlock(Material.END_STONE, "Kamień kresu");
        registerBlock(Material.GLASS, "Szkło");
        registerBlock(Material.GLOWSTONE, "Jasnogłaz");
        registerBlock(Material.GOLD_BLOCK, "Blok złota");
        registerBlock(Material.GRANITE, "Granit");
        registerBlock(Material.GRASS_BLOCK, "Blok trawy");
        registerBlock(Material.GRAVEL, "Żwir");
        registerBlock(Material.GREEN_WOOL, "Zielona wełna");
        registerBlock(Material.ICE, "Lód");
        registerBlock(Material.IRON_BLOCK, "Blok żelaza");
        registerBlock(Material.JUNGLE_PLANKS, "Dżunglowe deski");
        registerBlock(Material.JUNGLE_LOG, "Dżunglowy pień");
        registerBlock(Material.LAPIS_BLOCK, "Blok lazurytu");
        registerBlock(Material.LIME_WOOL, "Jasnozielona wełna");
        registerBlock(Material.MAGMA_BLOCK, "Blok magmy");
        registerBlock(Material.MOSS_BLOCK, "Blok mchu");
        registerBlock(Material.MUD, "Błoto");
        registerBlock(Material.NETHERRACK, "Netherrack");
        registerBlock(Material.OAK_PLANKS, "Dębowe deski");
        registerBlock(Material.OAK_LOG, "Dębowy pień");
        registerBlock(Material.OBSIDIAN, "Obsydian");
        registerBlock(Material.ORANGE_WOOL, "Pomarańczowa wełna");
        registerBlock(Material.PACKED_ICE, "Zbity lód");
        registerBlock(Material.PINK_WOOL, "Różowa wełna");
        registerBlock(Material.PRISMARINE, "Pryzmaryn");
        registerBlock(Material.PURPLE_WOOL, "Fioletowa wełna");
        registerBlock(Material.QUARTZ_BLOCK, "Blok kwarcu");
        registerBlock(Material.RED_WOOL, "Czerwona wełna");
        registerBlock(Material.REDSTONE_BLOCK, "Blok redstone");
        registerBlock(Material.SAND, "Piasek");
        registerBlock(Material.SANDSTONE, "Piaskowiec");
        registerBlock(Material.SNOW_BLOCK, "Blok śniegu");
        registerBlock(Material.SPRUCE_PLANKS, "Świerkowe deski");
        registerBlock(Material.SPRUCE_LOG, "Świerkowy pień");
        registerBlock(Material.STONE, "Kamień");
        registerBlock(Material.TERRACOTTA, "Terakota");
        registerBlock(Material.TUFF, "Tuf");
        registerBlock(Material.WHITE_WOOL, "Biała wełna");
        registerBlock(Material.YELLOW_WOOL, "Żółta wełna");
    }

    private static final List<String> EXTRA_26_2_POLISH_BLOCKS = List.of(
            "Siarka",
            "Ciosana siarka",
            "Wypolerowana siarka",
            "Cegły siarkowe",
            "Kolec siarkowy",
            "Silna siarka",
            "Cynobr",
            "Ciosany cynobr",
            "Wypolerowany cynobr",
            "Cegły cynobrowe"
    );

    private static void registerBlock(Material material, String polishName) {
        if (material != null && material.isBlock()) {
            POLISH_BLOCK_NAMES.put(material, polishName);
        }
    }

    private final Map<String, List<String>> letterExamples = new HashMap<>();
    private final Map<Location, SavedBlock> removedBlocks = new HashMap<>();

    private Phase phase = Phase.STOPPED;
    private String currentLetter = null;
    private int secondsRemaining = 0;
    private BukkitTask mainTask;

    @Override
    public void onEnable() {
        buildLetterExamples();

        var cmd = Objects.requireNonNull(getCommand("wyzwanie"), "Komenda /wyzwanie nie istnieje w plugin.yml");
        cmd.setExecutor(this);
        cmd.setTabCompleter(this);

        getLogger().info("WyzwanieLiterowe zostało włączone (Paper 26.2 / Java 21).");
    }

    @Override
    public void onDisable() {
        stopChallenge(false);
        restoreRemovedBlocks();
    }

    private void buildLetterExamples() {
        for (String letter : POLISH_LETTERS) {
            letterExamples.put(letter, new ArrayList<>());
        }

        for (String polishName : POLISH_BLOCK_NAMES.values()) {
            String first = extractFirstPolishLetter(polishName);
            if (first != null && letterExamples.containsKey(first)) {
                letterExamples.get(first).add(polishName);
            }
        }

        for (String extraBlock : EXTRA_26_2_POLISH_BLOCKS) {
            String first = extractFirstPolishLetter(extraBlock);
            if (first != null && letterExamples.containsKey(first)) {
                List<String> list = letterExamples.get(first);
                if (!list.contains(extraBlock)) {
                    list.add(extraBlock);
                }
            }
        }

        for (Material mat : Material.values()) {
            if (!mat.isBlock() || mat.isAir() || POLISH_BLOCK_NAMES.containsKey(mat)) {
                continue;
            }
            String readable = mat.name().replace('_', ' ').toLowerCase(Locale.ROOT);
            String first = extractFirstPolishLetter(readable);
            if (first != null && letterExamples.containsKey(first)) {
                List<String> list = letterExamples.get(first);
                if (list.size() < 12) {
                    list.add(capitalize(readable));
                }
            }
        }
    }

    private static String extractFirstPolishLetter(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String trimmed = text.trim().toUpperCase(new Locale("pl", "PL"));
        for (int i = 0; i < trimmed.length(); i++) {
            String ch = String.valueOf(trimmed.charAt(i));
            if (POLISH_LETTERS.contains(ch)) {
                return ch;
            }
        }
        return null;
    }

    private static String normalizePolish(String input) {
        String upper = input.toUpperCase(new Locale("pl", "PL"));
        String decomposed = Normalizer.normalize(upper, Normalizer.Form.NFD);
        return decomposed.replaceAll("\\p{M}+", "").replace('Ł', 'L');
    }

    private static String capitalize(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("wyzwanie.admin")) {
            sender.sendMessage(ChatColor.RED + "Nie masz uprawnień do użycia tej komendy.");
            return true;
        }

        if (args.length == 0) {
            sender.sendMessage(ChatColor.YELLOW + "Użycie: " + ChatColor.WHITE + "/wyzwanie <start|stop|on|off|status>");
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "start", "on" -> {
                if (phase != Phase.STOPPED && mainTask != null && !mainTask.isCancelled()) {
                    sender.sendMessage(ChatColor.YELLOW + "Wyzwanie Literowe jest już aktywne!");
                    return true;
                }
                startChallenge();
                sender.sendMessage(ChatColor.GREEN + "Uruchomiono Wyzwanie Literowe!");
                Bukkit.broadcastMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "[WYZWANIE LITEROWE] "
                        + ChatColor.GREEN + "Wyzwanie zostało włączone!");
            }
            case "stop", "off" -> {
                stopChallenge(true);
                sender.sendMessage(ChatColor.RED + "Zatrzymano Wyzwanie Literowe i przywrócono bloki.");
                Bukkit.broadcastMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "[WYZWANIE LITEROWE] "
                        + ChatColor.RED + "Wyzwanie zostało zatrzymane.");
            }
            case "status" -> sendStatus(sender);
            default -> sender.sendMessage(ChatColor.YELLOW + "Nieznana opcja. Użyj: "
                    + ChatColor.WHITE + "/wyzwanie <start|stop|on|off|status>");
        }
        return true;
    }

    private void sendStatus(CommandSender sender) {
        boolean active = phase != Phase.STOPPED && mainTask != null && !mainTask.isCancelled();
        sender.sendMessage(ChatColor.GOLD + "=== Status: Wyzwanie Literowe ===");
        sender.sendMessage(ChatColor.GRAY + "Stan: " + (active ? ChatColor.GREEN + "AKTYWNE" : ChatColor.RED + "ZATRZYMANE"));
        sender.sendMessage(ChatColor.GRAY + "Faza: " + ChatColor.AQUA + phaseNamePolish(phase));
        sender.sendMessage(ChatColor.GRAY + "Wylosowana litera: " + ChatColor.YELLOW + (currentLetter != null ? currentLetter : "brak"));
        sender.sendMessage(ChatColor.GRAY + "Pozostały czas fazy: " + ChatColor.WHITE + secondsRemaining + "s");
        sender.sendMessage(ChatColor.GRAY + "Zapisanych bloków do przywrócenia: " + ChatColor.WHITE + removedBlocks.size());
    }

    private String phaseNamePolish(Phase p) {
        return switch (p) {
            case STOPPED -> "Zatrzymane";
            case DRAWING -> "Losowanie litery";
            case COUNTDOWN -> "Odliczanie (20s na znalezienie bloku)";
            case REMOVED_BLOCKS -> "Usuwanie niepasujących bloków (10s)";
            case BREAK_TIME -> "Przerwa przed kolejnym losowaniem (30s)";
        };
    }

    private void startChallenge() {
        stopChallenge(false);
        beginDrawAnimation();
    }

    private void stopChallenge(boolean restoreBlocks) {
        if (mainTask != null) {
            mainTask.cancel();
            mainTask = null;
        }
        phase = Phase.STOPPED;
        currentLetter = null;
        secondsRemaining = 0;
        if (restoreBlocks) {
            restoreRemovedBlocks();
        }
    }

    private void beginDrawAnimation() {
        phase = Phase.DRAWING;
        secondsRemaining = 3;
        Random random = ThreadLocalRandom.current();

        Bukkit.broadcastMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "[WYZWANIE LITEROWE] "
                + ChatColor.YELLOW + "Trwa losowanie litery...");

        if (mainTask != null) {
            mainTask.cancel();
        }

        mainTask = Bukkit.getScheduler().runTaskTimer(this, new Runnable() {
            int ticks = 0;

            @Override
            public void run() {
                ticks++;
                String previewLetter = POLISH_LETTERS.get(random.nextInt(POLISH_LETTERS.size()));
                for (Player player : Bukkit.getOnlinePlayers()) {
                    player.sendTitle(
                            ChatColor.YELLOW + "Losowanie: " + ChatColor.GOLD + "" + ChatColor.BOLD + previewLetter,
                            ChatColor.GRAY + "Przygotuj się na wyzwanie literowe...",
                            0,
                            8,
                            2
                    );
                    player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.3f);
                }

                if (ticks >= 12) {
                    if (mainTask != null) {
                        mainTask.cancel();
                        mainTask = null;
                    }
                    finishDrawAndStartCountdown();
                }
            }
        }, 0L, 5L);
    }

    private void finishDrawAndStartCountdown() {
        currentLetter = POLISH_LETTERS.get(ThreadLocalRandom.current().nextInt(POLISH_LETTERS.size()));
        phase = Phase.COUNTDOWN;
        secondsRemaining = 20;

        List<String> examples = pickExamplesForLetter(currentLetter, 4);
        String examplesText = examples.isEmpty()
                ? "dowolny blok na literę " + currentLetter
                : String.join(", ", examples);

        Bukkit.broadcastMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "[WYZWANIE LITEROWE] "
                + ChatColor.GREEN + "Wylosowano literę: " + ChatColor.YELLOW + "" + ChatColor.BOLD + currentLetter);
        Bukkit.broadcastMessage(ChatColor.AQUA + "Przykładowe bloki: " + ChatColor.WHITE + examplesText);
        Bukkit.broadcastMessage(ChatColor.GRAY + "Masz " + ChatColor.WHITE + "20 sekund"
                + ChatColor.GRAY + ", aby stanąć na pasującym bloku!");

        for (Player player : Bukkit.getOnlinePlayers()) {
            player.sendTitle(
                    ChatColor.GREEN + "Litera: " + ChatColor.YELLOW + "" + ChatColor.BOLD + currentLetter,
                    ChatColor.AQUA + "Przykłady: " + ChatColor.WHITE + examplesText,
                    5,
                    40,
                    10
            );
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.1f);
        }

        mainTask = Bukkit.getScheduler().runTaskTimer(this, () -> {
            if (phase != Phase.COUNTDOWN) {
                return;
            }

            if (secondsRemaining > 0) {
                if (secondsRemaining <= 5 || secondsRemaining == 10 || secondsRemaining == 15) {
                    for (Player player : Bukkit.getOnlinePlayers()) {
                        player.sendActionBar(ChatColor.YELLOW + "Litera " + ChatColor.GOLD + currentLetter
                                + ChatColor.YELLOW + " — pozostało: " + ChatColor.RED + secondsRemaining + "s");
                        if (secondsRemaining <= 5) {
                            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, 1.5f);
                        }
                    }
                }
                secondsRemaining--;
                return;
            }

            if (mainTask != null) {
                mainTask.cancel();
                mainTask = null;
            }
            executeBlockRemovalPhase();
        }, 0L, 20L);
    }

    private List<String> pickExamplesForLetter(String letter, int count) {
        List<String> candidates = letterExamples.getOrDefault(letter, Collections.emptyList());
        if (candidates.isEmpty()) {
            return Collections.emptyList();
        }
        List<String> copy = new ArrayList<>(candidates);
        Collections.shuffle(copy, ThreadLocalRandom.current());
        return copy.subList(0, Math.min(count, copy.size()));
    }

    private void executeBlockRemovalPhase() {
        phase = Phase.REMOVED_BLOCKS;
        secondsRemaining = 10;
        removedBlocks.clear();

        int removedCount = removeNonMatchingBlocksAroundPlayers();

        Bukkit.broadcastMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "[WYZWANIE LITEROWE] "
                + ChatColor.RED + "Czas minął! " + ChatColor.GRAY + "Usunięto "
                + ChatColor.WHITE + removedCount + ChatColor.GRAY + " niepasujących bloków na "
                + ChatColor.WHITE + "10 sekund" + ChatColor.GRAY + ".");

        for (Player player : Bukkit.getOnlinePlayers()) {
            boolean safe = isStandingOnMatchingBlock(player, currentLetter);
            player.playSound(player.getLocation(),
                    safe ? Sound.ENTITY_EXPERIENCE_ORB_PICKUP : Sound.ENTITY_GENERIC_EXPLODE,
                    0.9f,
                    safe ? 1.2f : 0.8f);
            player.sendTitle(
                    safe ? ChatColor.GREEN + "Bezpiecznie!" : ChatColor.RED + "Bloki zniknęły!",
                    safe ? ChatColor.GRAY + "Stoisz na bloku pasującym do litery " + currentLetter
                            : ChatColor.GRAY + "Bloki wrócą za 10 sekund.",
                    0,
                    30,
                    10
            );
        }

        mainTask = Bukkit.getScheduler().runTaskTimer(this, () -> {
            if (phase != Phase.REMOVED_BLOCKS) {
                return;
            }

            if (secondsRemaining > 0) {
                for (Player player : Bukkit.getOnlinePlayers()) {
                    player.sendActionBar(ChatColor.RED + "Bloki wrócą za: " + ChatColor.WHITE + secondsRemaining + "s");
                }
                secondsRemaining--;
                return;
            }

            if (mainTask != null) {
                mainTask.cancel();
                mainTask = null;
            }
            restoreRemovedBlocks();
            beginBreakPhase();
        }, 0L, 20L);
    }

    private int removeNonMatchingBlocksAroundPlayers() {
        Set<Long> visitedChunks = new LinkedHashSet<>();
        List<Chunk> targetChunks = new ArrayList<>();

        for (Player player : Bukkit.getOnlinePlayers()) {
            Location loc = player.getLocation();
            World world = loc.getWorld();
            if (world == null) {
                continue;
            }
            int baseChunkX = loc.getBlockX() >> 4;
            int baseChunkZ = loc.getBlockZ() >> 4;

            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    int cx = baseChunkX + dx;
                    int cz = baseChunkZ + dz;
                    long key = (((long) world.getUID().hashCode()) << 32)
                            ^ (((long) cx & 0xFFFFFFFFL) << 16)
                            ^ ((long) cz & 0xFFFFFFFFL);
                    if (visitedChunks.add(key)) {
                        targetChunks.add(world.getChunkAt(cx, cz));
                    }
                }
            }
        }

        int count = 0;
        for (Chunk chunk : targetChunks) {
            World world = chunk.getWorld();
            int minX = chunk.getX() << 4;
            int minZ = chunk.getZ() << 4;
            int minY = world.getMinHeight();
            int maxY = world.getMaxHeight();

            for (int x = minX; x < minX + 16; x++) {
                for (int z = minZ; z < minZ + 16; z++) {
                    for (int y = minY; y < maxY; y++) {
                        Block block = world.getBlockAt(x, y, z);
                        if (shouldSkipRemoval(block) || matchesLetter(block.getType(), currentLetter)) {
                            continue;
                        }

                        Location copyLoc = block.getLocation().clone();
                        if (!removedBlocks.containsKey(copyLoc)) {
                            removedBlocks.put(copyLoc, new SavedBlock(copyLoc, block.getBlockData().clone()));
                            block.setType(Material.AIR, false);
                            count++;
                        }
                    }
                }
            }
        }
        return count;
    }

    private boolean shouldSkipRemoval(Block block) {
        Material type = block.getType();
        if (type.isAir() || type == Material.BEDROCK) {
            return true;
        }
        return block.getState() instanceof InventoryHolder;
    }

    private void restoreRemovedBlocks() {
        for (SavedBlock saved : removedBlocks.values()) {
            World world = saved.location().getWorld();
            if (world != null) {
                Block block = world.getBlockAt(saved.location());
                block.setBlockData(saved.blockData(), false);
            }
        }
        removedBlocks.clear();
    }

    private void beginBreakPhase() {
        phase = Phase.BREAK_TIME;
        secondsRemaining = 30;

        Bukkit.broadcastMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "[WYZWANIE LITEROWE] "
                + ChatColor.GREEN + "Bloki przywrócone! Następne losowanie za "
                + ChatColor.WHITE + "30 sekund" + ChatColor.GREEN + ".");

        mainTask = Bukkit.getScheduler().runTaskTimer(this, () -> {
            if (phase != Phase.BREAK_TIME) {
                return;
            }

            if (secondsRemaining > 0) {
                if (secondsRemaining <= 5 || secondsRemaining == 15 || secondsRemaining == 30) {
                    for (Player player : Bukkit.getOnlinePlayers()) {
                        player.sendActionBar(ChatColor.GREEN + "Przerwa — kolejne losowanie za: "
                                + ChatColor.WHITE + secondsRemaining + "s");
                    }
                }
                secondsRemaining--;
                return;
            }

            if (mainTask != null) {
                mainTask.cancel();
                mainTask = null;
            }
            beginDrawAnimation();
        }, 0L, 20L);
    }

    private boolean isStandingOnMatchingBlock(Player player, String letter) {
        if (letter == null) {
            return false;
        }
        Location loc = player.getLocation();
        Block underFeet = loc.clone().subtract(0, 0.2, 0).getBlock();
        Block below = loc.clone().subtract(0, 1.0, 0).getBlock();
        Block current = loc.getBlock();

        return (!underFeet.getType().isAir() && matchesLetter(underFeet.getType(), letter))
                || (!below.getType().isAir() && matchesLetter(below.getType(), letter))
                || (!current.getType().isAir() && matchesLetter(current.getType(), letter));
    }

    private boolean matchesLetter(Material material, String letter) {
        if (material == null || material.isAir() || letter == null) {
            return false;
        }
        String targetNorm = normalizePolish(letter);

        String polishName = POLISH_BLOCK_NAMES.get(material);
        if (polishName != null) {
            String firstPolish = extractFirstPolishLetter(polishName);
            if (firstPolish != null && normalizePolish(firstPolish).equals(targetNorm)) {
                return true;
            }
        }

        String englishName = material.name().replace('_', ' ');
        String firstEnglish = extractFirstPolishLetter(englishName);
        return firstEnglish != null && normalizePolish(firstEnglish).equals(targetNorm);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("wyzwanie.admin")) {
            return Collections.emptyList();
        }
        if (args.length == 1) {
            List<String> options = List.of("start", "stop", "on", "off", "status");
            String prefix = args[0].toLowerCase(Locale.ROOT);
            List<String> matches = new ArrayList<>();
            for (String opt : options) {
                if (opt.startsWith(prefix)) {
                    matches.add(opt);
                }
            }
            return matches;
        }
        return Collections.emptyList();
    }
}
