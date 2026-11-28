package dev.joinclick;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

public final class JoinClick extends JavaPlugin implements Listener {

    private final MiniMessage mm = MiniMessage.miniMessage();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        getServer().getPluginManager().registerEvents(this, this);
    }

    // MONITOR: выполняется после CMI, поэтому мы получаем уже готовое сообщение CMI
    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent e) {
        ConfigurationSection s = getConfig().getConfigurationSection("join");
        if (s == null || !s.getBoolean("enabled", true)) return;

        Player p = e.getPlayer();
        Component base = e.joinMessage();

        if ("CUSTOM".equalsIgnoreCase(s.getString("mode", "WRAP"))) {
            base = mm.deserialize(s.getString("custom-message", "<yellow>+ <player>"),
                    Placeholder.unparsed("player", p.getName()));
        }
        if (isBlank(base)) return; // сообщение скрыто (например, silent-вход) — не трогаем

        e.joinMessage(decorate(base, p, s, true));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent e) {
        ConfigurationSection s = getConfig().getConfigurationSection("quit");
        if (s == null || !s.getBoolean("enabled", true)) return;

        Player p = e.getPlayer();
        Component base = e.quitMessage();

        if ("CUSTOM".equalsIgnoreCase(s.getString("mode", "WRAP"))) {
            base = mm.deserialize(s.getString("custom-message", "<yellow>- <player>"),
                    Placeholder.unparsed("player", p.getName()));
        }
        if (isBlank(base)) return;

        e.quitMessage(decorate(base, p, s, false));
    }

    private Component decorate(Component base, Player p, ConfigurationSection s, boolean click) {
        Component c = base;

        String hover = s.getString("hover", "");
        if (!hover.isEmpty()) {
            c = c.hoverEvent(HoverEvent.showText(
                    mm.deserialize(hover, Placeholder.unparsed("player", p.getName()))));
        }

        if (click) {
            String cmd = s.getString("command", "/hi <player>").replace("<player>", p.getName());
            boolean run = "RUN_COMMAND".equalsIgnoreCase(s.getString("click-action", "SUGGEST_COMMAND"));
            c = c.clickEvent(run ? ClickEvent.runCommand(cmd) : ClickEvent.suggestCommand(cmd));
        }
        return c;
    }

    private boolean isBlank(Component c) {
        return c == null || PlainTextComponentSerializer.plainText().serialize(c).isBlank();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("joinclick.reload")) {
            sender.sendMessage(Component.text("Нет прав."));
            return true;
        }
        reloadConfig();
        sender.sendMessage(Component.text("JoinClick: конфиг перезагружен."));
        return true;
    }
}
