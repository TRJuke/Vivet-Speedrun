package com.vivet.speedrun.client.hud;

import com.vivet.speedrun.client.ClientState;
import com.vivet.speedrun.client.Cues;
import com.vivet.speedrun.client.Spectating;
import com.vivet.speedrun.client.ui.NameLabel;
import com.vivet.speedrun.client.ui.Clip;
import com.vivet.speedrun.client.ui.Marquee;
import com.vivet.speedrun.client.ui.Theme;
import com.vivet.speedrun.client.ui.UiScale;
import com.vivet.speedrun.client.ui.Wordmark;
import com.vivet.speedrun.game.PersonalBests;
import com.vivet.speedrun.game.ItemTiers;
import com.vivet.speedrun.game.Practice;
import com.vivet.speedrun.game.RunMode;
import com.vivet.speedrun.game.Target;
import com.vivet.speedrun.game.Time;
import com.vivet.speedrun.p2p.RankedApi;
import com.vivet.speedrun.p2p.Standings;
import com.vivet.speedrun.session.Racer;
import com.vivet.speedrun.session.Session;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

public final class RunHud {
    private static final int MARK_W = 74;

    private RunHud() {
    }

    public static void render(GuiGraphicsExtractor graphics) {
        Minecraft minecraft = Minecraft.getInstance();

        if (minecraft.player == null) return;

        boolean f3 = minecraft.debugEntries.isOverlayVisible();

        if (com.vivet.speedrun.client.replay.ReplayPlayback.isActive()) {
            if (!f3) drawCard(graphics, minecraft.font, replayCard());
            return;
        }

        if (Spectating.isActive()) {
            if (Spectating.blind()) {
                Theme.fill(graphics, 0, 0, UiScale.guiWidth(graphics), UiScale.guiHeight(graphics),
                        0xFF000000);
            }
            if (Spectating.heard() && !f3) drawCard(graphics, minecraft.font, watchCard());
            return;
        }

        drawLoadingBanner(graphics, minecraft);

        drawSpectatingBanner(graphics, minecraft);

        tickTowardTheRecord();

        tickCarryOn();

        if (!ClientState.isRunning() || f3) return;

        OpponentHud.render(graphics, minecraft.font);

        Font font = minecraft.font;
        boolean concealed = ItemRoll.isConcealing();

        List<PaceRow> pace = concealed ? List.of() : paceRows();
        List<Racer> racers = Session.racers();
        int lead = leadingCentis();
        String clock = HudCard.clockText(font, ClientState.elapsedCentis());
        String mode = RunMode.current().displayName();

        float shrink = HudCard.shrink();
        PaceRow against = shrunkAgainst(pace);
        int x = HudCard.spring(HudCard.MARGIN, SHUT_X, shrink);
        int y = HudCard.MARGIN;
        int kept = HudCard.SHRUNK_HEIGHT + warningsHeight(lead);
        int shut = shrunkWidth(font, clock, against);
        if (warningsHeight(lead) > 0) shut = Math.max(shut, HudCard.WIDTH);
        int width = HudCard.spring(HudCard.WIDTH, shut, shrink);
        int height = HudCard.spring(measureHeight(pace, racers, lead), kept, shrink);
        HudCard.begin(graphics, x, y, width, height, HudCard.RADIUS);

        int footerTop = y + measureHeight(pace, racers, lead) - footerHeight();
        int keep = y + HudCard.topPad(shrink) + HudCard.ICON + warningsHeight(lead);
        clipAboveMark(graphics, x, y, width, keep, footerTop, shrink);

        int cursor = y + HudCard.topPad(shrink);
        cursor = drawTop(graphics, font, x, cursor, concealed ? null : ClientState.target(), clock,
                Theme.TEXT);
        drawAgainst(graphics, font, x, y + HudCard.topPad(shrink), clock, against, shrink);
        cursor = drawCarryOn(graphics, font, x, cursor);
        cursor = drawRivalGap(graphics, font, x, cursor, lead);
        cursor = drawItemRow(graphics, font, x, cursor,
                concealed ? "???" : ClientState.targetName().getString(), concealed,
                ClientState.difficulty());
        cursor = drawPace(graphics, font, x, cursor, pace);
        Clip.off(graphics);
        drawFooter(graphics, font, x, cursor, mode);

        HudCard.end(graphics);
        drawMark(graphics, y, cursor, shrink);
    }

    private static void drawFooter(GuiGraphicsExtractor graphics, Font font, int x, int y,
                                   String mode) {
        int top = y + HudCard.GAP;

        int right = x + HudCard.WIDTH - HudCard.PAD;
        int room = HudCard.inner() - MARK_W - 8;
        Component hint = shrinkHint();

        int rows = hint == null ? 1 : 2;
        int first = top + (Wordmark.height() - HudCard.ROW * rows) / 2;
        int width = Math.min(font.width(mode), room);
        Marquee.drawLeft(graphics, font, mode, right - width, HudCard.textY(first), width,
                Theme.TEXT_MUTED);
        if (hint != null) {
            int hintWidth = Math.min(font.width(hint), room);
            Marquee.drawLeft(graphics, font, hint, right - hintWidth,
                    HudCard.textY(first + HudCard.ROW), hintWidth, Theme.TEXT_FAINT);
        }
    }

    private static void drawMark(GuiGraphicsExtractor graphics, int y, int footerTop, float shrink) {
        int openX = HudCard.MARGIN + HudCard.PAD;
        int shutX = HudCard.MARGIN;

        Wordmark.drawShadowed(graphics, HudCard.lerp(openX, shutX, HudCard.settled(shrink)),
                markY(y, footerTop, shrink), 1.0F);
    }

    private static int markY(int y, int footerTop, float shrink) {
        int openY = footerTop + HudCard.GAP;
        int shutY = y + (HudCard.SHRUNK_HEIGHT - Wordmark.height()) / 2;
        return HudCard.lerp(openY, shutY, HudCard.settled(shrink));
    }

    private static void clipAboveMark(GuiGraphicsExtractor graphics, int x, int y, int width,
                                      int keep, int footerTop, float shrink) {
        int bottom = Math.max(keep, markY(y, footerTop, shrink) - 4);
        Clip.on(graphics, x, y, x + width, bottom);
    }

    private static final int MARK_AIR = 12;

    private static final int SHUT_X = HudCard.MARGIN + MARK_W + MARK_AIR;

    private static final int AGAINST_AIR = 8;

    private static PaceRow shrunkAgainst(List<PaceRow> pace) {
        for (PaceRow row : pace) {
            if (row.targetCentis() > 0 && row.label().endsWith("Record")) return row;
        }
        for (PaceRow row : pace) {
            if (row.targetCentis() > 0) return row;
        }
        return null;
    }

    private static void drawAgainst(GuiGraphicsExtractor graphics, Font font, int x, int top,
                                    String clock, PaceRow against, float shrink) {
        if (against == null) return;
        float shown = (HudCard.settled(shrink) - 0.6F) / 0.4F;
        if (shown <= 0.05F) return;
        int alpha = Math.round(Math.min(1.0F, shown) * 255.0F);
        int textX = x + HudCard.PAD + HudCard.ICON + CLOCK_AIR + HudCard.clockWidth(font, clock)
                + AGAINST_AIR;

        int clockFoot = top + (HudCard.ICON - 7 * HudCard.CLOCK_SCALE) / 2 + 7 * HudCard.CLOCK_SCALE;
        graphics.text(font, Component.literal(against.note()), textX, clockFoot - 7,
                (alpha << 24) | (against.color() & 0xFFFFFF));
    }

    private static Component shrinkHint() {
        var key = com.vivet.speedrun.client.VivetSpeedrunClient.SHRINK_HUD;
        if (!HudCard.open() || key.isUnbound()) return null;
        return Component.translatable("vivet.hud.shrink_hint", key.getTranslatedKeyMessage());
    }

    private static int drawTop(GuiGraphicsExtractor graphics, Font font, int x, int y,
                               net.minecraft.world.item.ItemStack item, String clock, int color) {
        int left = x + HudCard.PAD;
        if (item != null) {
            var pose = graphics.pose();
            pose.pushMatrix();
            pose.translate(left, y);
            pose.scale(2.0F, 2.0F);
            graphics.item(item, 0, 0);
            pose.popMatrix();
        } else {
            com.vivet.speedrun.client.ui.BigText.centered(graphics, font, Component.literal("?"),
                    left + HudCard.ICON / 2, y + (HudCard.ICON - 14) / 2, Theme.TEXT_FAINT, 2, 0);
        }

        HudCard.clock(graphics, font, clock, left + HudCard.ICON + CLOCK_AIR, y, color);
        return y + HudCard.ICON;
    }

    private static final int CLOCK_AIR = 12;

    private static int shrunkWidth(Font font, String clock, PaceRow against) {
        int width = HudCard.PAD + HudCard.ICON + CLOCK_AIR + HudCard.clockWidth(font, clock)
                + HudCard.PAD;
        if (against != null) width += AGAINST_AIR + font.width(against.note());
        return width;
    }

    private static int warningsHeight(int lead) {
        return carryOnHeight() + rivalGapHeight(lead);
    }

    private static int drawItemRow(GuiGraphicsExtractor graphics, Font font, int x, int y,
                                   String name, boolean concealed,
                                   com.vivet.speedrun.game.Difficulty band) {
        int top = y + HudCard.GAP;
        int textY = HudCard.textY(top);
        int right = x + HudCard.WIDTH - HudCard.PAD;

        String level = band.displayName();
        int levelWidth = font.width(level);
        graphics.text(font, Component.literal(level), right - levelWidth, textY,
                HudCard.readable(band.color()));

        Marquee.drawLeft(graphics, font, HudCard.bold(name), x + HudCard.PAD, textY,
                HudCard.inner() - levelWidth - 10, concealed ? Theme.TEXT_FAINT : Theme.TEXT);
        return top + HudCard.ROW;
    }

    private static int lastBeat = -1;

    private static int beatingToward;

    private static int beatsSounded;

    private static final int DOUBLE_UNDER_CENTIS = 5 * Time.CENTIS_PER_SECOND;

    private static void tickTowardTheRecord() {
        if (!ClientState.isRunning() || ItemRoll.isConcealing()) {
            silence();
            beatingToward = 0;
            return;
        }

        int elapsed = ClientState.elapsedCentis();
        int target = nextTargetCentis(elapsed);

        if (beatingToward > 0 && beatingToward != target && elapsed >= beatingToward) {
            if (lastBeat >= 0) Cues.recordGone();
            silence();
        }
        beatingToward = target;

        if (target <= 0) {
            silence();
            return;
        }

        int left = target - elapsed;
        if (left <= 0 || left > PRECISE_UNDER_CENTIS) {
            silence();
            return;
        }

        int half = Time.CENTIS_PER_SECOND / 2;
        int beat = (left + half - 1) / half;
        if (left > DOUBLE_UNDER_CENTIS && beat % 2 != 0) beat += 1;

        if (beat == lastBeat) return;
        lastBeat = beat;

        Cues.recordTick(left, nextNote());
    }

    private static void silence() {
        lastBeat = -1;
        beatsSounded = 0;
    }

    private static boolean nextNote() {
        return beatsSounded++ % 2 == 1;
    }

    private static int nextTargetCentis(int elapsed) {
        int soonest = 0;

        for (PaceRow row : paceRows()) {
            int target = row.targetCentis();
            if (target <= elapsed) continue;
            if (soonest == 0 || target < soonest) soonest = target;
        }
        return soonest;
    }

    private static int drawPace(GuiGraphicsExtractor graphics, Font font, int x, int y,
                                List<PaceRow> rows) {
        if (rows.isEmpty()) return y;
        int cursor = HudCard.heading(graphics, font, Component.translatable("vivet.hud.to_beat"),
                x + HudCard.PAD, y + HudCard.GAP);

        for (int i = 0; i < rows.size(); i++) {
            if (i > 0) cursor += PACE_AIR;
            cursor = drawPaceRow(graphics, font, x, cursor, rows.get(i));
        }
        return cursor;
    }

    private static final int PACE_AIR = 6;

    private static int paceHeight(List<PaceRow> rows) {
        if (rows.isEmpty()) return 0;
        int height = HudCard.GAP + HudCard.ROW + 4;
        for (int i = 0; i < rows.size(); i++) {
            if (i > 0) height += PACE_AIR;
            height += paceRowHeight(rows.get(i));
        }
        return height;
    }

    private record PaceRow(String label, int targetCentis, String note, int color) {
    }

    private static final int PRECISE_UNDER_CENTIS = 10 * Time.CENTIS_PER_SECOND;

    private static String countdown(int centis) {
        return centis <= PRECISE_UNDER_CENTIS
                ? precise(centis)
                : Time.format(Time.toSeconds(centis));
    }

    private static String precise(int centis) {
        if (centis >= 60 * Time.CENTIS_PER_SECOND) return Time.formatPrecise(centis);
        return (centis / Time.CENTIS_PER_SECOND) + ".%02d".formatted(centis % Time.CENTIS_PER_SECOND);
    }

    private static List<PaceRow> paceRows() {
        List<PaceRow> rows = new ArrayList<>();

        int elapsed = ClientState.elapsedCentis();
        String itemId = ClientState.targetId();
        RunMode mode = RunMode.current();

        Standings.adoptYourBest(mode, Session.isSetSeed(), itemId);

        int best = PersonalBests.bestCentisOf(
                PersonalBests.itemKey(mode, Session.isSetSeed(), itemId));

        if (Practice.isActive()) {
            rows.add(best >= 0
                    ? paceRow("Practice Best", best, elapsed)
                    : new PaceRow("Practice Best", 0, "first try", Theme.TEXT_FAINT));

            int real = realBest(itemId);
            if (real > 0) rows.add(paceRow("Your Best", real, elapsed));

            return rows;
        }

        rows.add(best >= 0
                ? paceRow("Your Best", best, elapsed)
                : new PaceRow("Your Best", 0, "first try", Theme.TEXT_FAINT));

        if (!mode.isRecorded()) return rows;

        Standings.Answer boards = Standings.current();
        if (boards == null) return rows;

        if (Session.isSetSeed()) {
            Integer seedBest = Standings.bestCentis(boards.seed);
            if (seedBest != null) rows.add(paceRow("Seed Record", seedBest, elapsed));

            addCutoff(rows, "Seed Top 100", boards.seed, elapsed);
            return rows;
        }

        Integer itemBest = Standings.bestCentis(boards.item);
        if (itemBest != null) rows.add(paceRow("Item Record", itemBest, elapsed));

        addCutoff(rows, "Item Top 100", boards.item, elapsed);
        addCutoff(rows, bandLabel(), boards.band, elapsed);

        return rows;
    }

    private static int realBest(String itemId) {
        Target chosen = itemId == null ? null : ItemTiers.byId(itemId);
        if (chosen == null) return 0;

        RankedApi.Found found = com.vivet.speedrun.p2p.CollectionBook.get(
                ItemTiers.ratingKey(chosen));
        return found == null || found.best == null ? 0 : found.best;
    }

    private static String bandLabel() {
        return ClientState.difficulty().displayName() + " Top 100";
    }

    private static void addCutoff(List<PaceRow> rows, String label, Standings.Board board,
                                  int elapsed) {
        if (board == null) return;

        Integer cutoff = Standings.cutoffCentis(board);
        if (cutoff == null) {
            rows.add(new PaceRow(label, 0, "any finish", Theme.SUCCESS));
            return;
        }
        rows.add(paceRow(label, cutoff, elapsed));
    }

    private static PaceRow paceRow(String label, int targetCentis, int elapsedCentis) {
        int difference = targetCentis - elapsedCentis;

        if (difference < 0) {
            return new PaceRow(label, targetCentis, "+" + precise(-difference), Theme.DANGER);
        }

        return new PaceRow(label, targetCentis, "-" + countdown(difference),
                HudCard.countdownColor(difference));
    }

    private static int drawPaceRow(GuiGraphicsExtractor graphics, Font font, int x, int top,
                                   PaceRow row) {
        int y = HudCard.textY(top);
        int left = x + HudCard.PAD;
        int right = x + HudCard.WIDTH - HudCard.PAD;

        String note = row.note();
        int noteWidth = font.width(note);
        graphics.text(font, Component.literal(note), right - noteWidth, y, row.color());

        String value = row.targetCentis() > 0 ? Time.formatPrecise(row.targetCentis()) : "";
        int room = HudCard.inner() - noteWidth - 8;
        int labelWidth = Math.min(font.width(row.label()), room - (value.isEmpty() ? 0
                : font.width(value) + 6));
        Marquee.drawLeft(graphics, font, row.label(), left, y, labelWidth, Theme.TEXT_MUTED);
        if (!value.isEmpty()) {
            graphics.text(font, Component.literal(value), left + labelWidth + 6, y, Theme.TEXT);
        }

        int cursor = top + HudCard.ROW;
        if (row.targetCentis() > 0) {
            float remaining = 1.0F - ClientState.elapsedCentis() / (float) row.targetCentis();
            HudCard.bar(graphics, x + HudCard.PAD, cursor + 2, HudCard.inner(), remaining,
                    row.color());
            cursor += 2 + HudCard.BAR;
        }
        return cursor;
    }

    private static int paceRowHeight(PaceRow row) {
        return HudCard.ROW + (row.targetCentis() > 0 ? 2 + HudCard.BAR : 0);
    }

    private static int drawRivalGap(GuiGraphicsExtractor graphics, Font font, int x, int y,
                                    int leading) {
        if (leading <= 0) return y;
        int top = y + HudCard.GAP;

        int left = leading - ClientState.elapsedCentis();
        String text = left > 0
                ? countdown(left) + " to lead"
                : "Lead lost";

        graphics.text(font, HudCard.bold(text), x + HudCard.PAD, HudCard.textY(top),
                left > PRECISE_UNDER_CENTIS ? Theme.WARNING : Theme.DANGER);
        return top + HudCard.ROW;
    }

    private static int leadingCentis() {
        int best = 0;
        for (Racer racer : Session.racers()) {
            if (racer.status != Racer.Status.FINISHED) continue;
            if (racer.name.equals(Session.localName())) continue;

            int centis = racer.centis > 0 ? racer.centis : Time.toCentis(racer.seconds);
            if (best == 0 || centis < best) best = centis;
        }
        return best;
    }

    private static void drawLoadingBanner(GuiGraphicsExtractor graphics, Minecraft minecraft) {
        List<String> waiting = Session.stillLoading();
        if (waiting.isEmpty()) return;

        Font font = minecraft.font;
        Component headline = Component.translatable("vivet.hud.waiting_to_load");
        Component names = Component.literal(String.join(", ", waiting));

        int left = Session.startWaitSecondsLeft();
        Component clock = left < 0
                ? Component.empty()
                : Component.translatable("vivet.hud.giving_up_in", Time.format(left));

        int width = Math.max(Math.max(font.width(headline), font.width(names)),
                font.width(clock)) + 24;
        int height = left < 0 ? 30 : 41;
        int x = (UiScale.guiWidth(graphics) - width) / 2;
        int y = 16;

        Theme.roundedRect(graphics, x, y, width, height, Theme.PANEL);
        Theme.roundedOutline(graphics, x, y, width, height, Theme.BORDER);

        graphics.centeredText(font, headline, x + width / 2, y + 7, Theme.TEXT);
        graphics.centeredText(font, names, x + width / 2, y + 18, Theme.TEXT_MUTED);

        if (left >= 0) {
            graphics.centeredText(font, clock, x + width / 2, y + 29, Theme.TEXT_FAINT);
        }
    }

    private static void drawSpectatingBanner(GuiGraphicsExtractor graphics, Minecraft minecraft) {
        if (!com.vivet.speedrun.client.ResultsPrompt.isParked()) return;

        Font font = minecraft.font;
        Component headline = Component.translatable("vivet.hud.spectating");
        Component hint = Component.translatable("vivet.hud.spectating_hint",
                com.vivet.speedrun.client.VivetSpeedrunClient.OPEN_SCREEN
                        .getTranslatedKeyMessage());

        int width = Math.max(font.width(headline), font.width(hint)) + 24;
        int height = 30;
        int x = (UiScale.guiWidth(graphics) - width) / 2;
        int y = 16;

        Theme.roundedRect(graphics, x, y, width, height, Theme.PANEL);
        Theme.roundedOutline(graphics, x, y, width, height, Theme.BORDER);

        graphics.centeredText(font, headline, x + width / 2, y + 7, Theme.TEXT);
        graphics.centeredText(font, hint, x + width / 2, y + 18, Theme.TEXT_FAINT);
    }

    private static int drawCarryOn(GuiGraphicsExtractor graphics, Font font, int x, int y) {
        if (!Session.isCarryingOn()) return y;

        float share = Session.carryOnShare();
        int percent = (int) Math.floor(share * 100.0F);
        boolean out = percent <= 0;

        int color = out ? Theme.DANGER
                : percent <= 25 ? Theme.WARNING
                : Theme.SUCCESS;

        int left = x + HudCard.PAD;
        int right = x + HudCard.WIDTH - HudCard.PAD;
        int cursor = HudCard.heading(graphics, font, Component.translatable("vivet.hud.alone"),
                left, y + HudCard.GAP);

        long millis = Session.carryOnMillisLeft();
        String time = Time.format((int) ((millis + 999L) / 1000L));
        graphics.text(font, Component.translatable("vivet.hud.alone.left", time), left,
                HudCard.textY(cursor), Theme.TEXT_MUTED);

        Component worth = out
                ? Component.translatable("vivet.hud.alone.none")
                : Component.translatable("vivet.hud.alone.share", percent);
        graphics.text(font, worth, right - font.width(worth), HudCard.textY(cursor), color);
        cursor += HudCard.ROW + 2;

        HudCard.bar(graphics, left, cursor, HudCard.inner(), share, color);
        return cursor + HudCard.BAR;
    }

    private static int carryOnHeight() {
        return Session.isCarryingOn()
                ? HudCard.GAP + HudCard.ROW + 4 + HudCard.ROW + 2 + HudCard.BAR : 0;
    }

    private static int carryOnStage;

    private static void tickCarryOn() {
        if (!Session.isCarryingOn()) {
            carryOnStage = 0;
            return;
        }

        int percent = (int) Math.floor(Session.carryOnShare() * 100.0F);
        int stage = percent <= 0 ? 3 : percent <= 25 ? 2 : 1;
        if (stage <= carryOnStage) return;

        carryOnStage = stage;
        switch (stage) {
            case 1 -> Cues.carryOnStarted();
            case 2 -> Cues.carryOnLow();
            default -> Cues.carryOnGone();
        }
    }

    private static int rivalGapHeight(int lead) {
        return lead > 0 ? HudCard.GAP + HudCard.ROW : 0;
    }

    private static int footerHeight() {
        return HudCard.GAP + Wordmark.height() + HudCard.PAD;
    }

    private record WatchCard(String racer, net.minecraft.world.item.ItemStack target, String targetName,
                             int centis, boolean away, com.vivet.speedrun.game.Difficulty band, String mode,
                             String watchingWord, List<Component> under, boolean ended) {
    }

    private static WatchCard watchCard() {
        String racer = Spectating.racer();
        String next = Spectating.next();
        String ended = Spectating.endLine();

        List<Component> under = new ArrayList<>();
        if (!ended.isEmpty()) {
            under.add(Component.literal(ended));
        } else {
            boolean eyes = com.vivet.speedrun.client.replay.SpectateEyes.available();
            boolean inside = eyes && com.vivet.speedrun.client.replay.SpectateEyes.inside();

            boolean locked = Spectating.locked();
            if (!locked && !inside) {
                under.add(Component.translatable("vivet.watch.teleport",
                        com.vivet.speedrun.client.VivetSpeedrunClient.REROLL.getTranslatedKeyMessage(),
                        racer));
            }
            if (locked) {
            } else if (inside) {
                under.add(Component.translatable("vivet.watch.leave_eyes",
                        net.minecraft.client.Minecraft.getInstance().options.keyShift.getTranslatedKeyMessage()));
            } else if (eyes) {
                under.add(Component.translatable("vivet.watch.enter_eyes",
                        com.vivet.speedrun.client.VivetSpeedrunClient.OPEN_SCREEN.getTranslatedKeyMessage()));
            } else if (!next.isEmpty()) {
                under.add(Component.translatable("vivet.watch.switch",
                        com.vivet.speedrun.client.VivetSpeedrunClient.OPEN_SCREEN
                                .getTranslatedKeyMessage(), next));
            }
            if (eyes && Spectating.staff() && !next.isEmpty()) {
                under.add(Component.literal("Press = for Next Player"));
            }
        }
        return new WatchCard(racer, Spectating.target(), Spectating.targetName(), Spectating.centis(),
                Spectating.away(), Spectating.band(), Spectating.modeName(),
                Component.translatable("vivet.watch.watching").getString(), under, !ended.isEmpty());
    }

    private static WatchCard replayCard() {
        var playback = com.vivet.speedrun.client.replay.ReplayPlayback.get();
        var match = playback.replay().match();
        Target target = ItemTiers.byId(match.itemId);
        net.minecraft.world.item.ItemStack stack = target == null
                ? new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BARRIER)
                : target.displayStack();
        String racer = playback.watchedName();

        List<Component> under = new ArrayList<>();
        under.add(Component.translatable("vivet.watch.teleport",
                com.vivet.speedrun.client.VivetSpeedrunClient.REROLL.getTranslatedKeyMessage(), racer));
        String other = playback.otherName();
        if (!other.isEmpty()) {
            under.add(Component.translatable("vivet.watch.switch",
                    com.vivet.speedrun.client.VivetSpeedrunClient.OPEN_SCREEN.getTranslatedKeyMessage(), other));
        }
        under.add(Component.translatable("vivet.replay.controls_hint",
                com.vivet.speedrun.client.VivetSpeedrunClient.REPLAY_CONTROLS.getTranslatedKeyMessage()));

        com.vivet.speedrun.game.Difficulty band = com.vivet.speedrun.game.Difficulty.byId(match.band);
        return new WatchCard(racer, stack, target == null ? "" : target.displayName().getString(),
                playback.raceCentis(), playback.away(),
                band == null ? com.vivet.speedrun.game.Difficulty.MEDIUM : band,
                match.mode().displayName(), Component.translatable("vivet.replay.watching").getString(),
                under, false);
    }

    private static void drawCard(GuiGraphicsExtractor graphics, Font font, WatchCard card) {
        String racer = card.racer();
        List<Component> under = card.under();
        String clock = HudCard.clockText(font, card.centis());

        int full = HudCard.PAD + HudCard.ICON + HudCard.GAP + HudCard.ROW
                + HudCard.GAP + HudCard.ROW * (1 + under.size()) + footerHeight();
        float shrink = HudCard.shrink();
        int x = HudCard.spring(HudCard.MARGIN, SHUT_X, shrink);
        int y = HudCard.MARGIN;
        HudCard.begin(graphics, x, y,
                HudCard.spring(HudCard.WIDTH, shrunkWidth(font, clock, null), shrink),
                HudCard.spring(full, HudCard.SHRUNK_HEIGHT, shrink),
                HudCard.RADIUS);

        clipAboveMark(graphics, x, y, HudCard.spring(HudCard.WIDTH, shrunkWidth(font, clock, null),
                shrink), y + HudCard.topPad(shrink) + HudCard.ICON, y + full - footerHeight(), shrink);

        int cursor = y + HudCard.topPad(shrink);
        cursor = drawTop(graphics, font, x, cursor, card.target(), clock,
                card.away() ? Theme.WARNING : Theme.TEXT);
        cursor = drawItemRow(graphics, font, x, cursor, card.targetName(), false, card.band());
        cursor += HudCard.GAP;

        int textY = HudCard.textY(cursor);
        Component watchingWord = Component.literal(card.watchingWord());
        graphics.text(font, watchingWord, x + HudCard.PAD, textY, Theme.TEXT_FAINT);
        int nameX = x + HudCard.PAD + font.width(watchingWord) + 4;
        NameLabel.drawTaggedScrolling(graphics, font, NameLabel.of(racer), racer, nameX, textY,
                x + HudCard.WIDTH - HudCard.PAD - nameX, Theme.TEXT);
        cursor += HudCard.ROW;

        for (Component line : under) {
            Marquee.drawLeft(graphics, font, line.getString(), x + HudCard.PAD,
                    HudCard.textY(cursor), HudCard.inner(),
                    card.ended() ? Theme.WARNING : Theme.TEXT_MUTED);
            cursor += HudCard.ROW;
        }

        Clip.off(graphics);
        drawFooter(graphics, font, x, cursor, card.mode());
        HudCard.end(graphics);
        drawMark(graphics, y, cursor, shrink);
    }

    private static int measureHeight(List<PaceRow> pace, List<Racer> racers, int lead) {
        return HudCard.PAD + HudCard.ICON
                + HudCard.GAP + HudCard.ROW
                + carryOnHeight()
                + paceHeight(pace)
                + rivalGapHeight(lead)
                + footerHeight();
    }
}
