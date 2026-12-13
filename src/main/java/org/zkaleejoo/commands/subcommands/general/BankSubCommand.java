package org.zkaleejoo.commands.subcommands.general;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.zkaleejoo.MaxClans;
import org.zkaleejoo.commands.SubCommand;
import org.zkaleejoo.models.Clan;
import org.zkaleejoo.models.ClanPlayer;
import org.zkaleejoo.models.ClanQuest;
import org.zkaleejoo.models.ClanRole;
import org.zkaleejoo.utils.MessageUtils;
import org.zkaleejoo.utils.SoundUtils;

import java.util.UUID;
import org.zkaleejoo.utils.FoliaCompat;
import java.util.List;
import java.util.Locale;

public class BankSubCommand extends SubCommand {

    public BankSubCommand(MaxClans plugin) {
        super(plugin, "bank", "banco");
    }

    @Override
    public String getPermission() {
        return "maxclans.command.bank";
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        Player player = (Player) sender;
        Clan clan = plugin.getClanManager().getClanByPlayer(player.getUniqueId());
        if (clan == null) {
            MessageUtils.send(player, MessageUtils.toComponent(
                    plugin.getMainConfigManager().getPrefix() + plugin.getMainConfigManager()
                            .getMessage("not-in-clan", "&cYou are not in a clan.")));
            return;
        }

        if (plugin.getClanLevelManager() != null && !plugin.getClanLevelManager().hasBankAccess(clan.getLevel())) {
            MessageUtils.send(player, MessageUtils.toComponent(
                    plugin.getMainConfigManager().getPrefix() + plugin.getMainConfigManager()
                            .getMessage("bank-locked",
                                    "&cAccess to the Clan Bank unlocks at Clan &eLevel 2&c. Current level: &e{level}")
                            .replace("{level}", String.valueOf(clan.getLevel()))));
            SoundUtils.playSound(player, "ENTITY_VILLAGER_NO", 1.0f, 0.9f);
            return;
        }

        if (args.length == 1 || args[1].equalsIgnoreCase("balance") || args[1].equalsIgnoreCase("saldo")) {
            showBalance(player, clan);
            return;
        }

        String sub = args[1].toLowerCase(java.util.Locale.ROOT);
        if (sub.equals("deposit") || sub.equals("depositar")) {
            transfer(player, clan, args, false);
        } else if (sub.equals("withdraw") || sub.equals("retirar")) {
            transfer(player, clan, args, true);
        } else {
            MessageUtils.send(player, MessageUtils.toComponent(
                    plugin.getMainConfigManager().getPrefix() + plugin.getMainConfigManager()
                            .getMessage("usage-bank",
                                    "&cUsage: /clan bank [deposit <amount> | withdraw <amount> | balance]")));
        }
    }

    private void showBalance(Player player, Clan clan) {
        String formattedBal = String.format(Locale.US, "%,.2f", clan.getBankBalance());
        String prefix = plugin.getMainConfigManager().getPrefix();
        MessageUtils.send(player, MessageUtils.toComponent(
                prefix + plugin.getMainConfigManager().getMessage("bank-balance",
                        "&#FDE047&lClan Bank: &#6EE7B7${balance}&e coins.")
                        .replace("{balance}", formattedBal)));
        SoundUtils.playSound(player, "BLOCK_NOTE_BLOCK_PLING", 0.8f, 1.4f);
    }


    private void transfer(Player player, Clan clan, String[] args, boolean withdrawal) {
        ClanPlayer member = clan.getMember(player.getUniqueId());
        if (withdrawal && (member == null || !member.hasRoleAtLeast(ClanRole.MODERATOR))) {
            reply(player, "bank-no-permission", "&cOnly clan leaders and moderators can withdraw.");
            return;
        }
        if (args.length != 3) {
            reply(player, "usage-bank", "&cUsage: /clan bank [deposit <amount> | withdraw <amount> | balance]");
            return;
        }
        double amount;
        try {
            if (args[2].length() > 32 || !args[2].matches("[0-9]+(?:\\.[0-9]+)?")) throw new NumberFormatException();
            java.math.BigDecimal parsed = new java.math.BigDecimal(args[2]).stripTrailingZeros();
            if (parsed.scale() > 2 || parsed.signum() <= 0 || parsed.compareTo(java.math.BigDecimal.valueOf(1_000_000_000L)) > 0)
                throw new NumberFormatException();
            amount = parsed.doubleValue();
        } catch (NumberFormatException ex) {
            reply(player, "invalid-amount", "&cEnter a positive amount with up to two decimal places.");
            return;
        }
        if (!Bukkit.getPluginManager().isPluginEnabled("Vault") || !Vault.available()) {
            reply(player, "bank-unavailable", "&cNo economy provider is available.");
            return;
        }
        if (!clan.beginBankTransfer()) {
            reply(player, "bank-busy", "&cA bank transfer is pending.");
            return;
        }
        UUID id = UUID.randomUUID();
        plugin.getClanStorage().prepareTransfer(clan, id, player.getUniqueId(), amount, withdrawal).thenAccept(prepared -> {
            if (!prepared) {
                clan.endBankTransfer();
                if (plugin.isEnabled()) FoliaCompat.runForEntity(plugin, player, () ->
                        reply(player, "bank-insufficient-clan", "&cInsufficient clan funds."));
                return;
            }
            if (!plugin.isEnabled()) return;
            Runnable cancel = () -> finish(player, clan, id, amount, withdrawal, false);
            FoliaCompat.runForEntity(plugin, player, () -> {
                ClanPlayer current = clan.getMember(player.getUniqueId());
                if (!player.isOnline() || current == null || !player.hasPermission(getPermission())
                        || !plugin.getClanLevelManager().hasBankAccess(clan.getLevel())
                        || (withdrawal && !current.hasRoleAtLeast(ClanRole.MODERATOR))
                        || !Bukkit.getPluginManager().isPluginEnabled("Vault")) {
                    cancel.run();
                    return;
                }
                try {
                    boolean paid = Vault.pay(player, amount, withdrawal);
                    finish(player, clan, id, amount, withdrawal, paid);
                } catch (RuntimeException | LinkageError failure) {
                    plugin.getLogger().log(java.util.logging.Level.SEVERE, "Uncertain Vault result. Reconcile transfer " + id, failure);
                    reply(player, "bank-error-transaction", "&cError processing economy transaction.");
                }
            }, cancel);
        });
    }

    private void finish(Player player, Clan clan, UUID id, double amount, boolean withdrawal, boolean paid) {
        plugin.getClanStorage().finishTransfer(clan.getName(), id, paid).thenAccept(balance -> {
            clan.setBankBalance(balance);
            clan.endBankTransfer();
            if (plugin.isEnabled()) FoliaCompat.runForEntity(plugin, player, () -> {
                if (!paid) reply(player, "bank-error-transaction", "&cError processing economy transaction.");
                else if (withdrawal) notifyWithdraw(player, clan, amount);
                else notifyDeposit(player, clan, amount);
            });
        });
    }

    private void reply(Player player, String key, String fallback) {
        MessageUtils.sendMessage(player, plugin.getMainConfigManager().getPrefix() + plugin.getMainConfigManager().getMessage(key, fallback));
    }

    private static final class Vault {
        static net.milkbowl.vault.economy.Economy provider() {
            var registration = Bukkit.getServicesManager().getRegistration(net.milkbowl.vault.economy.Economy.class);
            return registration != null && registration.getPlugin().isEnabled() ? registration.getProvider() : null;
        }

        static boolean available() {
            try {
                return provider() != null;
            } catch (LinkageError incompatible) {
                return false;
            }
        }

        static boolean pay(Player player, double amount, boolean withdrawal) {
            var economy = provider();
            if (economy == null || !economy.isEnabled()) return false;
            int digits = economy.fractionalDigits();
            if (digits >= 0 && java.math.BigDecimal.valueOf(amount).stripTrailingZeros().scale() > digits) return false;
            var result = withdrawal ? economy.depositPlayer(player, amount) : economy.withdrawPlayer(player, amount);
            return result.transactionSuccess();
        }
    }

    private void notifyDeposit(Player player, Clan clan, double amount) {
        String formatted = String.format(Locale.US, "%,.2f", amount);
        String prefix = plugin.getMainConfigManager().getPrefix();
        String msg = prefix + plugin.getMainConfigManager().getMessage("bank-deposited",
                "&aYou deposited &#6EE7B7${amount}&a into the clan bank.")
                .replace("{amount}", formatted);
        MessageUtils.send(player, MessageUtils.toComponent(msg));
        SoundUtils.playSound(player, "ENTITY_PLAYER_LEVELUP", 0.7f, 1.6f);

        if (plugin.getClanQuestManager() != null) {
            plugin.getClanQuestManager().incrementProgress(clan, ClanQuest.QuestType.DONATE_BANK, "COINS",
                    (int) amount);
        }

        String broadcastMsg = prefix + plugin.getMainConfigManager().getMessage("bank-deposited-broadcast",
                "&e{player} deposited &#6EE7B7${amount}&e into the clan bank.")
                .replace("{player}", player.getName())
                .replace("{amount}", formatted);

        for (var memberUuid : clan.getMembers().keySet()) {
            Player m = Bukkit.getPlayer(memberUuid);
            if (m != null && m.isOnline() && !m.equals(player)) {
                MessageUtils.send(m, MessageUtils.toComponent(broadcastMsg));
            }
        }
    }

    private void notifyWithdraw(Player player, Clan clan, double amount) {
        String formatted = String.format(Locale.US, "%,.2f", amount);
        String prefix = plugin.getMainConfigManager().getPrefix();
        String msg = prefix + plugin.getMainConfigManager().getMessage("bank-withdrawn",
                "&eYou withdrew &#6EE7B7${amount}&e from the clan bank.")
                .replace("{amount}", formatted);
        MessageUtils.send(player, MessageUtils.toComponent(msg));
        SoundUtils.playSound(player, "BLOCK_NOTE_BLOCK_PLING", 0.9f, 1.2f);

        String broadcastMsg = prefix + plugin.getMainConfigManager().getMessage("bank-withdrawn-broadcast",
                "&#FDA4AF{player} withdrew &#FDE047${amount}&#FDA4AF from the clan bank.")
                .replace("{player}", player.getName())
                .replace("{amount}", formatted);

        for (var memberUuid : clan.getMembers().keySet()) {
            Player m = Bukkit.getPlayer(memberUuid);
            if (m != null && m.isOnline() && !m.equals(player)) {
                MessageUtils.send(m, MessageUtils.toComponent(broadcastMsg));
            }
        }
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        if (args.length == 2) {
            return filterCompletions(List.of("deposit", "withdraw", "balance"), args[1]);
        }
        return super.tabComplete(sender, args);
    }
}
