package pl.ksawu.bannercreator;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Color;
import org.bukkit.DyeColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.Particle;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BannerMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.block.banner.Pattern;
import org.bukkit.block.banner.PatternType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class BannerCreatorPlugin extends JavaPlugin implements Listener {
    private static final String PREFIX = ChatColor.DARK_PURPLE + "[" + ChatColor.LIGHT_PURPLE + "BannerCreator" + ChatColor.DARK_PURPLE + "] ";
    private static final String MENU_TITLE = "§8BannerCreator §7- §dEdytor";
    private final Map<UUID, String> chatPrompts = new ConcurrentHashMap<>();
    private final Map<UUID, BukkitRunnable> modelTasks = new ConcurrentHashMap<>();
    private final DyeColor[] colors = DyeColor.values();
    private final String[] poses = {"STOI", "BIEGNIE", "SKACZE", "MACHANIE"};

    @Override public void onEnable() {
        saveDefaultConfig();
        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info("BannerCreator 1.1.0 uruchomiony!");
    }

    @Override public boolean onCommand(org.bukkit.command.CommandSender sender, org.bukkit.command.Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) { sender.sendMessage("Tej komendy może użyć tylko gracz."); return true; }
        boolean admin = command.getName().equalsIgnoreCase("banneradmin");
        if (admin && !player.hasPermission("bannercreator.admin")) { player.sendMessage(PREFIX + ChatColor.RED + "Nie masz uprawnień."); return true; }
        if (!admin && !player.hasPermission("bannercreator.use")) { player.sendMessage(PREFIX + ChatColor.RED + "Nie masz uprawnień."); return true; }
        openMainMenu(player); return true;
    }

    private String path(Player p, String key) { return "players." + p.getUniqueId() + "." + key; }
    private String get(Player p, String key, String fallback) { return getConfig().getString(path(p, key), fallback); }
    private void set(Player p, String key, String value) { getConfig().set(path(p, key), value); saveConfig(); }
    private boolean getBoolean(Player p, String key, boolean fallback) { return getConfig().getBoolean(path(p, key), fallback); }
    private void setBoolean(Player p, String key, boolean value) { getConfig().set(path(p, key), value); saveConfig(); }
    private double scale(Player p) { return Math.max(0.5, Math.min(3.0, getConfig().getDouble(path(p, "scale"), 1.0))); }
    private void setScale(Player p, double value) { getConfig().set(path(p, "scale"), Math.max(0.5, Math.min(3.0, value))); saveConfig(); }

    private ItemStack item(Material material, String name, String... lore) {
        ItemStack stack = new ItemStack(material); ItemMeta meta = stack.getItemMeta();
        meta.setDisplayName(color(name)); List<String> lines = new ArrayList<>();
        for (String line : lore) lines.add(color(line)); meta.setLore(lines);
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS); stack.setItemMeta(meta); return stack;
    }
    private String color(String text) { return ChatColor.translateAlternateColorCodes('&', text); }
    private void fill(Inventory inv) { ItemStack pane = item(Material.BLACK_STAINED_GLASS_PANE, " "); for (int i=0;i<inv.getSize();i++) inv.setItem(i,pane); }

    private void openMainMenu(Player p) {
        Inventory inv = Bukkit.createInventory(null, 27, MENU_TITLE); fill(inv);
        inv.setItem(10, item(Material.NAME_TAG, "&dGłówny napis", "&7Teraz: &f"+get(p,"title","LIFE SMP"), "&eKliknij, aby zmienić."));
        inv.setItem(11, item(Material.PAPER, "&dPodtytuł", "&7Teraz: &f"+get(p,"subtitle","ZAGRAJ"), "&eKliknij, aby zmienić."));
        inv.setItem(12, skinIcon(p));
        inv.setItem(13, item(Material.ARMOR_STAND, "&dAnimacja postaci", "&7Teraz: &f"+get(p,"pose","MACHANIE"), "&eKliknij, aby wybrać."));
        inv.setItem(14, item(Material.PURPLE_DYE, "&dKolor główny", "&7Teraz: &f"+get(p,"primary","PURPLE"), "&eKliknij, aby zmienić."));
        inv.setItem(15, item(Material.MAGENTA_DYE, "&dKolor dodatkowy", "&7Teraz: &f"+get(p,"accent","PINK"), "&eKliknij, aby zmienić."));
        inv.setItem(16, item(Material.GLOWSTONE_DUST, "&dCząsteczki", "&7Status: "+(getBoolean(p,"particles",true)?"&aWłączone":"&cWyłączone"), "&eKliknij, aby przełączyć."));
        inv.setItem(19, item(Material.REDSTONE, "&cZmniejsz model", "&7Zmniejsz skalę o 0.1"));
        inv.setItem(20, item(Material.EMERALD, "&aPowiększ model", "&7Powiększ skalę o 0.1"));
        inv.setItem(21, item(Material.ARMOR_STAND, "&dSkala modelu: &f"+String.format(Locale.US,"%.1f",scale(p)), "&7Zakres: 0.5 - 3.0", "&7Zmiana przyciskami obok."));
        inv.setItem(23, item(Material.END_CRYSTAL, "&dPostaw model 3D", "&7Pojawi się przed Tobą w świecie.", "&eKliknij, aby postawić."));
        inv.setItem(24, item(Material.BARRIER, "&cUsuń swój model", "&7Usuwa model postawiony przez Ciebie."));
        inv.setItem(26, item(Material.WHITE_BANNER, "&aOdbierz przedmiot-sztandar", "&7Zwykły przedmiot z wybranymi wzorami."));
        p.openInventory(inv);
    }

    private ItemStack skinIcon(Player p) {
        ItemStack head = new ItemStack(Material.PLAYER_HEAD); SkullMeta meta = (SkullMeta) head.getItemMeta();
        String skin = get(p,"skin",p.getName()); OfflinePlayer offline = Bukkit.getOfflinePlayer(skin); meta.setOwningPlayer(offline);
        meta.setDisplayName(color("&dSkin postaci")); meta.setLore(List.of(color("&7Nick: &f"+skin),color("&eKliknij, aby zmienić nick skina."))); head.setItemMeta(meta); return head;
    }

    @EventHandler public void onClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p) || !e.getView().getTitle().contains("BannerCreator")) return;
        e.setCancelled(true); if (e.getClickedInventory()==null || e.getClickedInventory()!=e.getView().getTopInventory()) return;
        switch(e.getRawSlot()) {
            case 10 -> prompt(p,"title","Wpisz główny napis bannera:");
            case 11 -> prompt(p,"subtitle","Wpisz podtytuł bannera:");
            case 12 -> prompt(p,"skin","Wpisz nick gracza, którego głowę/skin chcesz pokazać:");
            case 13 -> cyclePose(p);
            case 14 -> cycleColor(p,"primary");
            case 15 -> cycleColor(p,"accent");
            case 16 -> { setBoolean(p,"particles",!getBoolean(p,"particles",true)); openMainMenu(p); }
            case 19 -> { setScale(p,scale(p)-0.1); openMainMenu(p); }
            case 20 -> { setScale(p,scale(p)+0.1); openMainMenu(p); }
            case 23 -> { placeModel(p); p.closeInventory(); }
            case 24 -> { removeModels(p); p.sendMessage(PREFIX+ChatColor.GREEN+"Usunięto Twoje modele."); openMainMenu(p); }
            case 26 -> giveBanner(p);
            default -> { }
        }
    }
    @EventHandler public void onDrag(InventoryDragEvent e) { if(e.getView().getTitle().contains("BannerCreator")) e.setCancelled(true); }

    private void prompt(Player p,String key,String message) { p.closeInventory(); chatPrompts.put(p.getUniqueId(),key); p.sendMessage(PREFIX+ChatColor.YELLOW+message); p.sendMessage(PREFIX+ChatColor.GRAY+"Wpisz 'anuluj', aby przerwać."); }
    @EventHandler public void onChat(AsyncPlayerChatEvent e) {
        Player p=e.getPlayer(); String key=chatPrompts.remove(p.getUniqueId()); if(key==null)return; e.setCancelled(true); String value=e.getMessage().trim();
        new BukkitRunnable(){ public void run(){ if(value.equalsIgnoreCase("anuluj")){openMainMenu(p);return;} if(value.isBlank()||value.length()>32){prompt(p,key,"Tekst musi mieć 1-32 znaki. Wpisz ponownie:");return;} set(p,key,value); p.sendMessage(PREFIX+ChatColor.GREEN+"Zapisano: "+value); openMainMenu(p); }}.runTask(this);
    }
    private void cyclePose(Player p){String cur=get(p,"pose","MACHANIE");int i=0;for(int n=0;n<poses.length;n++)if(poses[n].equalsIgnoreCase(cur))i=(n+1)%poses.length;set(p,"pose",poses[i]);openMainMenu(p);}
    private void cycleColor(Player p,String key){String cur=get(p,key,key.equals("primary")?"PURPLE":"PINK");int i=0;for(int n=0;n<colors.length;n++)if(colors[n].name().equalsIgnoreCase(cur))i=(n+1)%colors.length;set(p,key,colors[i].name());openMainMenu(p);}

    private ItemStack createBanner(Player p) {
        DyeColor primary=dye(get(p,"primary","PURPLE"),DyeColor.PURPLE), accent=dye(get(p,"accent","PINK"),DyeColor.PINK);
        ItemStack banner=new ItemStack(Material.WHITE_BANNER); BannerMeta meta=(BannerMeta)banner.getItemMeta(); meta.setBaseColor(primary);
        meta.addPattern(new Pattern(accent,PatternType.BORDER)); meta.addPattern(new Pattern(primary,PatternType.CREEPER)); meta.addPattern(new Pattern(accent,PatternType.GRADIENT));
        meta.setDisplayName(color("&d"+get(p,"title","LIFE SMP")));
        meta.setLore(List.of(color("&7"+get(p,"subtitle","ZAGRAJ")),color("&8──────────────"),color("&7Skin: &f"+get(p,"skin",p.getName())),color("&7Poza: &f"+get(p,"pose","MACHANIE")),color("&7Skala modelu: &f"+String.format(Locale.US,"%.1f",scale(p))),color("&8BannerCreator 3D")));
        banner.setItemMeta(meta); return banner;
    }

    // Creates a world-space 3D display model from an ItemDisplay banner, a floating title and a player-head display.
    private void placeModel(Player p) {
        Location base=p.getLocation().add(p.getLocation().getDirection().normalize().multiply(2.4));
        base.setYaw(p.getLocation().getYaw()+180); base.setPitch(0);
        String tag="bc_owner_"+p.getUniqueId().toString().replace("-",""); removeModels(p);
        float s=(float)scale(p);
        ItemDisplay cloth=base.getWorld().spawn(base,ItemDisplay.class, d->{
            d.setItemStack(createBanner(p)); d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            d.setBillboard(Display.Billboard.FIXED); d.setPersistent(true); d.addScoreboardTag(tag);
            d.setTransformation(new Transformation(new Vector3f(0,0,0),new AxisAngle4f(),new Vector3f(1.25f*s,1.65f*s,0.22f*s),new AxisAngle4f()));
        });
        Location headLoc=base.clone().add(0,1.25*s,0.12*s);
        ItemStack head=new ItemStack(Material.PLAYER_HEAD); SkullMeta sm=(SkullMeta)head.getItemMeta(); sm.setOwningPlayer(Bukkit.getOfflinePlayer(get(p,"skin",p.getName()))); head.setItemMeta(sm);
        ItemDisplay headDisplay=base.getWorld().spawn(headLoc,ItemDisplay.class,d->{d.setItemStack(head);d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.HEAD);d.setBillboard(Display.Billboard.FIXED);d.setPersistent(true);d.addScoreboardTag(tag);d.setTransformation(new Transformation(new Vector3f(0,0,0),new AxisAngle4f(),new Vector3f(.55f*s,.55f*s,.55f*s),new AxisAngle4f()));});
        Location textLoc=base.clone().add(0,-0.98*s,0.18*s);
        base.getWorld().spawn(textLoc,TextDisplay.class,d->{d.setText(color("&l&d"+get(p,"title","LIFE SMP")+"\n&f"+get(p,"subtitle","ZAGRAJ")));d.setBillboard(Display.Billboard.FIXED);d.setAlignment(TextDisplay.TextAlignment.CENTER);d.setSeeThrough(true);d.setBackgroundColor(Color.fromARGB(0,0,0,0));d.setPersistent(true);d.addScoreboardTag(tag);d.setTransformation(new Transformation(new Vector3f(0,0,0),new AxisAngle4f(),new Vector3f(.8f*s,.8f*s,.8f*s),new AxisAngle4f()));});
        BukkitRunnable old=modelTasks.remove(p.getUniqueId()); if(old!=null) old.cancel();
        final Location headBase=headLoc.clone(); final String pose=get(p,"pose","MACHANIE"); final boolean particles=getBoolean(p,"particles",true);
        BukkitRunnable task=new BukkitRunnable(){ int tick=0; public void run(){
            if(!cloth.isValid()||!headDisplay.isValid()||!textLoc.getWorld().isChunkLoaded(textLoc.getBlockX()>>4,textLoc.getBlockZ()>>4)){cancel();return;}
            tick++;
            double bob=pose.equalsIgnoreCase("SKACZE")?Math.abs(Math.sin(tick*0.16))*0.22*s:pose.equalsIgnoreCase("BIEGNIE")?Math.sin(tick*0.28)*0.07*s:0;
            headDisplay.teleport(headBase.clone().add(0,bob,0));
            float yaw=pose.equalsIgnoreCase("MACHANIE")?(float)(Math.sin(tick*0.12)*12):pose.equalsIgnoreCase("BIEGNIE")?(float)(Math.sin(tick*0.3)*8):0;
            headDisplay.setRotation(base.getYaw()+yaw,0);
            if(particles && tick%5==0){
                Location fx=base.clone().add((Math.random()-0.5)*1.25*s,Math.random()*1.7*s,(Math.random()-0.5)*0.18*s);
                base.getWorld().spawnParticle(Particle.DUST,fx,1,0,0,0,new Particle.DustOptions(dyeColor(get(p,"primary","PURPLE")),1.0f));
            }
        }};
        task.runTaskTimer(this,1L,2L); modelTasks.put(p.getUniqueId(),task);
        p.sendMessage(PREFIX+ChatColor.GREEN+"Postawiono model 3D. Skala: "+String.format(Locale.US,"%.1f",s)+". Zmienisz ją w /banner.");
    }
    private void removeModels(Player p){BukkitRunnable task=modelTasks.remove(p.getUniqueId());if(task!=null)task.cancel();String tag="bc_owner_"+p.getUniqueId().toString().replace("-","");for(org.bukkit.World w:Bukkit.getWorlds())for(Entity entity:w.getEntities())if(entity.getScoreboardTags().contains(tag))entity.remove();}
    private void giveBanner(Player p){ItemStack banner=createBanner(p);Map<Integer,ItemStack> leftovers=p.getInventory().addItem(banner);leftovers.values().forEach(i->p.getWorld().dropItemNaturally(p.getLocation(),i));p.sendMessage(PREFIX+ChatColor.GREEN+"Otrzymałeś sztandar!");p.closeInventory();}
    private DyeColor dye(String name,DyeColor fallback){try{return DyeColor.valueOf(name.toUpperCase(Locale.ROOT));}catch(IllegalArgumentException ex){return fallback;}}
    private Color dyeColor(String name){return switch(dye(name,DyeColor.PURPLE)){case RED->Color.RED;case BLUE->Color.BLUE;case CYAN->Color.AQUA;case GREEN->Color.LIME;case YELLOW->Color.YELLOW;case ORANGE->Color.ORANGE;case PINK->Color.FUCHSIA;case WHITE->Color.WHITE;case BLACK->Color.BLACK;case GRAY->Color.GRAY;case LIGHT_GRAY->Color.SILVER;case BROWN->Color.MAROON;default->Color.PURPLE;};}
}
