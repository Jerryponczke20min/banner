package pl.ksawu.bannercreator;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.data.BlockData;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.*;

public final class BannerCreatorPlugin extends JavaPlugin implements Listener {
    private final Map<String, Model> models = new LinkedHashMap<>();
    private final Map<UUID, String> editing = new HashMap<>();

    @Override public void onEnable() {
        saveDefaultConfig();
        loadModels();
        for (Model model : models.values()) spawnModel(model);
        Bukkit.getPluginManager().registerEvents(this, this);
        Objects.requireNonNull(getCommand("banner")).setExecutor(this);
        getLogger().info("BannerCreator 3D uruchomiony.");
    }

    @Override public void onDisable() {
        saveModels();
        for (Model model : models.values()) clearEntities(model);
    }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Tej komendy może użyć tylko gracz.");
            return true;
        }
        if (!player.hasPermission("bannercreator.use")) {
            player.sendMessage("§cNie masz uprawnień.");
            return true;
        }
        if (args.length == 0) {
            player.sendMessage("§6BannerCreator 3D §7| §e/banner create <nazwa> §7| §e/banner edit <nazwa> §7| §e/banner add §7| §e/banner menu §7| §e/banner save");
            return true;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "create" -> {
                if (args.length < 2) { player.sendMessage("§cUżycie: /banner create <nazwa>"); return true; }
                String name = cleanName(args[1]);
                if (models.containsKey(name)) { player.sendMessage("§cModel o takiej nazwie już istnieje."); return true; }
                Model model = new Model(name, player.getLocation().getBlockX() + 0.5,
                        player.getLocation().getBlockY(), player.getLocation().getBlockZ() + 2.0,
                        player.getWorld().getName());
                models.put(name, model);
                editing.put(player.getUniqueId(), name);
                player.sendMessage("§aUtworzono model §e" + name + "§a. Trzymaj blok w ręce i użyj §e/banner add§a.");
                openMenu(player);
            }
            case "edit" -> {
                if (args.length < 2 || !models.containsKey(args[1])) { player.sendMessage("§cNie znaleziono modelu. Użyj /banner list."); return true; }
                editing.put(player.getUniqueId(), args[1]);
                clearEntities(models.get(args[1]));
                spawnModel(models.get(args[1]));
                player.sendMessage("§aEdytujesz model §e" + args[1]);
                openMenu(player);
            }
            case "menu" -> openMenu(player);
            case "add" -> addHeldBlock(player);
            case "save" -> { saveModels(); player.sendMessage("§aZapisano modele."); }
            case "remove" -> {
                String name = editing.get(player.getUniqueId());
                if (name == null) { player.sendMessage("§cNajpierw wybierz model: /banner edit <nazwa>"); return true; }
                Model model = models.remove(name);
                if (model != null) clearEntities(model);
                editing.remove(player.getUniqueId());
                saveModels();
                player.sendMessage("§aUsunięto model §e" + name);
            }
            case "list" -> {
                player.sendMessage("§6Modele: §f" + (models.isEmpty() ? "brak" : String.join(", ", models.keySet())));
            }
            default -> player.sendMessage("§cNieznana komenda. Użyj /banner.");
        }
        return true;
    }

    private String cleanName(String name) { return name.replaceAll("[^A-Za-z0-9_-]", "_"); }

    private Model selected(Player player) {
        String name = editing.get(player.getUniqueId());
        return name == null ? null : models.get(name);
    }

    private void addHeldBlock(Player player) {
        Model model = selected(player);
        if (model == null) { player.sendMessage("§cNajpierw: /banner create <nazwa> lub /banner edit <nazwa>"); return; }
        Material material = player.getInventory().getItemInMainHand().getType();
        if (!material.isBlock() || material.isAir()) { player.sendMessage("§cTrzymaj blok w głównej ręce."); return; }
        Part part = new Part(material.name(), model.parts.size() * 0.55, 0, 0);
        model.parts.add(part);
        spawnModel(model);
        saveModels();
        player.sendMessage("§aDodano blok §e" + material.name() + "§a do modelu.");
    }

    private void openMenu(Player player) {
        if (selected(player) == null) { player.sendMessage("§cNajpierw wybierz model: /banner create <nazwa>"); return; }
        Inventory inv = Bukkit.createInventory(null, 27, "§0BannerCreator 3D");
        set(inv, 10, Material.LIME_CONCRETE, "§aDodaj blok", "§7Trzymaj blok w ręce i kliknij.");
        set(inv, 11, Material.AMETHYST_SHARD, "§dPowiększ", "§7Zwiększa skalę modelu.");
        set(inv, 12, Material.ENDER_EYE, "§bPomniejsz", "§7Zmniejsza skalę modelu.");
        set(inv, 13, Material.CLOCK, "§eObróć 15°", "§7Obrót wokół osi Y.");
        set(inv, 14, Material.COMPASS, "§bPrzesuń do przodu", "§7Przesuwa model o 0.5 bloku.");
        set(inv, 15, Material.REDSTONE, "§cPrzesuń do tyłu", "§7Cofa model o 0.5 bloku.");
        set(inv, 16, Material.WRITABLE_BOOK, "§aZapisz", "§7Zapisuje model.");
        set(inv, 22, Material.BARRIER, "§cZamknij", "§7Zamyka edytor.");
        player.openInventory(inv);
    }

    private void set(Inventory inv, int slot, Material material, String name, String lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        meta.setLore(List.of(lore));
        item.setItemMeta(meta);
        inv.setItem(slot, item);
    }

    @EventHandler public void onInventoryClick(InventoryClickEvent event) {
        if (!event.getView().getTitle().equals("§0BannerCreator 3D")) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) return;
        Model model = selected(player);
        if (model == null) { player.closeInventory(); return; }
        switch (event.getRawSlot()) {
            case 10 -> { player.closeInventory(); addHeldBlock(player); }
            case 11 -> { model.scale = Math.min(4.0f, model.scale + 0.1f); refresh(model); openMenu(player); }
            case 12 -> { model.scale = Math.max(0.1f, model.scale - 0.1f); refresh(model); openMenu(player); }
            case 13 -> { model.rotation += 15.0f; refresh(model); openMenu(player); }
            case 14 -> { model.z += 0.5; refresh(model); openMenu(player); }
            case 15 -> { model.z -= 0.5; refresh(model); openMenu(player); }
            case 16 -> { saveModels(); player.sendMessage("§aZapisano model."); openMenu(player); }
            case 22 -> player.closeInventory();
        }
    }

    private void refresh(Model model) {
        clearEntities(model);
        spawnModel(model);
        saveModels();
    }

    private void clearEntities(Model model) {
        for (UUID id : model.entityIds) {
            var entity = Bukkit.getEntity(id);
            if (entity != null) entity.remove();
        }
        model.entityIds.clear();
    }

    private void spawnModel(Model model) {
        var world = Bukkit.getWorld(model.world);
        if (world == null) return;
        Location base = new Location(world, model.x, model.y, model.z);
        for (Part part : model.parts) {
            Material material = Material.matchMaterial(part.material);
            if (material == null || !material.isBlock()) continue;
            BlockData data = Bukkit.createBlockData(material);
            BlockDisplay display = world.spawn(base.clone(), BlockDisplay.class, entity -> {
                entity.setBlock(data);
                entity.setBillboard(Display.Billboard.FIXED);
                entity.setPersistent(false);
                entity.setTransformation(new Transformation(
                        new Vector3f((float) part.x, (float) part.y, (float) part.z),
                        new AxisAngle4f((float) Math.toRadians(model.rotation), 0, 1, 0),
                        new Vector3f(model.scale, model.scale, model.scale),
                        new AxisAngle4f()
                ));
            });
            model.entityIds.add(display.getUniqueId());
        }
    }

    private void saveModels() {
        getConfig().set("models", null);
        for (Model model : models.values()) {
            String path = "models." + model.name;
            getConfig().set(path + ".world", model.world);
            getConfig().set(path + ".x", model.x);
            getConfig().set(path + ".y", model.y);
            getConfig().set(path + ".z", model.z);
            getConfig().set(path + ".scale", model.scale);
            getConfig().set(path + ".rotation", model.rotation);
            List<Map<String, Object>> parts = new ArrayList<>();
            for (Part part : model.parts) {
                Map<String, Object> map = new LinkedHashMap<>();
                map.put("material", part.material); map.put("x", part.x); map.put("y", part.y); map.put("z", part.z);
                parts.add(map);
            }
            getConfig().set(path + ".parts", parts);
        }
        saveConfig();
    }

    private void loadModels() {
        if (!getConfig().isConfigurationSection("models")) return;
        for (String name : Objects.requireNonNull(getConfig().getConfigurationSection("models")).getKeys(false)) {
            String path = "models." + name;
            Model model = new Model(name, getConfig().getDouble(path + ".x"), getConfig().getDouble(path + ".y"),
                    getConfig().getDouble(path + ".z"), getConfig().getString(path + ".world", "world"));
            model.scale = (float) getConfig().getDouble(path + ".scale", 1.0);
            model.rotation = (float) getConfig().getDouble(path + ".rotation", 0.0);
            for (Map<?, ?> map : getConfig().getMapList(path + ".parts")) {
                model.parts.add(new Part(String.valueOf(map.get("material")),
                        number(map.get("x")), number(map.get("y")), number(map.get("z"))));
            }
            models.put(name, model);
        }
    }

    private double number(Object value) { return value instanceof Number n ? n.doubleValue() : 0.0; }

    private static final class Model {
        final String name, world;
        double x, y, z;
        float scale = 1.0f, rotation = 0.0f;
        final List<Part> parts = new ArrayList<>();
        final Set<UUID> entityIds = new HashSet<>();
        Model(String name, double x, double y, double z, String world) {
            this.name = name; this.x = x; this.y = y; this.z = z; this.world = world;
        }
    }
    private record Part(String material, double x, double y, double z) {}
}
