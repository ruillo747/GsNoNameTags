package ru.gsdev.gsNoNameTags;
//CODED BY RUHILLO/RuilloYT
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class NoNameTags extends JavaPlugin implements Listener {

    private boolean pluginEnabled;
    private boolean hideInAllWorlds;
    private List<String> enabledWorlds;
    private Map<String, Boolean> playerToggles;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        loadConfiguration();
        playerToggles = new HashMap<>();

        getServer().getPluginManager().registerEvents(this, this);


        for (Player player : Bukkit.getOnlinePlayers()) {
            setupPlayerScoreboard(player);
        }

        getLogger().info("GsNoNameTags плагин успешно загружен!");
    }

    @Override
    public void onDisable() {

        for (Player player : Bukkit.getOnlinePlayers()) {
            player.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
        }

        getLogger().info("GsNoNameTags плагин отключен!");
    }

    private void loadConfiguration() {
        reloadConfig();
        pluginEnabled = getConfig().getBoolean("enable-plugin", true);
        hideInAllWorlds = getConfig().getBoolean("hide-in-all-worlds", true);
        enabledWorlds = getConfig().getStringList("worlds");

        if (enabledWorlds == null) {
            enabledWorlds = new ArrayList<>();
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();


        Bukkit.getScheduler().runTaskLater(this, () -> {
            setupPlayerScoreboard(player);


            for (Player other : Bukkit.getOnlinePlayers()) {
                if (!other.equals(player)) {
                    setupPlayerScoreboard(other);
                }
            }
        }, 5L);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onWorldChange(PlayerChangedWorldEvent event) {
        Player player = event.getPlayer();
        setupPlayerScoreboard(player);
    }

    private void setupPlayerScoreboard(Player player) {
        if (!pluginEnabled) {
            player.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
            return;
        }


        if (!isEnabledInWorld(player.getWorld())) {
            player.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
            return;
        }


        if (playerToggles.containsKey(player.getName()) && !playerToggles.get(player.getName())) {
            player.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
            return;
        }


        Scoreboard personalScoreboard = Bukkit.getScoreboardManager().getNewScoreboard();


        boolean isModerator = player.hasPermission("nonametags.seeall");

        if (isModerator) {

            Team visibleTeam = personalScoreboard.registerNewTeam("allVisible");
            visibleTeam.setOption(Team.Option.NAME_TAG_VISIBILITY, Team.OptionStatus.ALWAYS);
            visibleTeam.setOption(Team.Option.COLLISION_RULE, Team.OptionStatus.ALWAYS);


            for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                if (!visibleTeam.hasEntry(onlinePlayer.getName())) {
                    visibleTeam.addEntry(onlinePlayer.getName());
                }
            }
        } else {

            Team hiddenTeam = personalScoreboard.registerNewTeam("allHidden");
            hiddenTeam.setOption(Team.Option.NAME_TAG_VISIBILITY, Team.OptionStatus.NEVER);
            hiddenTeam.setOption(Team.Option.COLLISION_RULE, Team.OptionStatus.NEVER);


            for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                if (!hiddenTeam.hasEntry(onlinePlayer.getName())) {
                    hiddenTeam.addEntry(onlinePlayer.getName());
                }
            }
        }


        player.setScoreboard(personalScoreboard);


        if (!isModerator) {
            player.setPlayerListName("");
        } else {
            player.setPlayerListName(player.getName());
        }
    }

    private boolean isEnabledInWorld(World world) {
        if (hideInAllWorlds) {
            return true;
        }

        return enabledWorlds.contains(world.getName());
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!command.getName().equalsIgnoreCase("nonametags")) {
            return false;
        }

        if (args.length == 0) {
            sender.sendMessage("§6GsNoNameTags §7v" + getDescription().getVersion());
            sender.sendMessage("§7Используйте: §e/nonametags reload §7или §e/nonametags toggle");
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "reload":
                if (!sender.hasPermission("nonametags.reload")) {
                    sender.sendMessage("§cУ вас нет прав для выполнения этой команды!");
                    return true;
                }

                loadConfiguration();


                for (Player player : Bukkit.getOnlinePlayers()) {
                    setupPlayerScoreboard(player);
                }

                sender.sendMessage("§aКонфигурация GsNoNameTags перезагружена!");
                return true;

            case "toggle":
                if (!(sender instanceof Player)) {
                    sender.sendMessage("§cЭта команда доступна только для игроков!");
                    return true;
                }

                if (!sender.hasPermission("nonametags.toggle")) {
                    sender.sendMessage("§cУ вас нет прав для выполнения этой команды!");
                    return true;
                }

                Player player = (Player) sender;
                String playerName = player.getName();
                boolean currentState = playerToggles.getOrDefault(playerName, true);
                boolean newState = !currentState;

                playerToggles.put(playerName, newState);

                if (newState) {
                    setupPlayerScoreboard(player);
                    sender.sendMessage("§aСкрытие nametag'ов включено!");
                } else {
                    player.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
                    player.setPlayerListName(player.getName());
                    sender.sendMessage("§cСкрытие nametag'ов отключено!");
                }

                return true;

            default:
                sender.sendMessage("§cНеизвестная команда! Используйте: reload или toggle");
                return true;
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!command.getName().equalsIgnoreCase("nonametags")) {
            return null;
        }

        if (args.length == 1) {
            List<String> completions = new ArrayList<>();
            if (sender.hasPermission("nonametags.reload")) {
                completions.add("reload");
            }
            if (sender.hasPermission("nonametags.toggle") && sender instanceof Player) {
                completions.add("toggle");
            }
            return completions;
        }

        return new ArrayList<>();
    }
}