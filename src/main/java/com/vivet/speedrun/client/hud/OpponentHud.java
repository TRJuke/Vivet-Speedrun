package com.vivet.speedrun.client.hud;

import com.vivet.speedrun.client.screen.OpponentCard;
import com.vivet.speedrun.client.ui.BigText;
import com.vivet.speedrun.client.ui.Cosmetics;
import com.vivet.speedrun.client.ui.Clip;
import com.vivet.speedrun.client.ui.Marquee;
import com.vivet.speedrun.client.ui.NameLabel;
import com.vivet.speedrun.client.ui.PlayerHead;
import com.vivet.speedrun.client.ui.RankEmblem;
import com.vivet.speedrun.client.ui.Ranks;
import com.vivet.speedrun.client.ui.Theme;
import com.vivet.speedrun.client.ui.UiScale;
import com.vivet.speedrun.game.Time;
import com.vivet.speedrun.p2p.MojangAuth;
import com.vivet.speedrun.p2p.RankedApi;
import com.vivet.speedrun.p2p.Wardrobe;
import com.vivet.speedrun.session.Racer;
import com.vivet.speedrun.session.Session;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

public final class OpponentHud {
    private static final int EMBLEM = 26;

    private static final int FEED = 3;

    private static final int STAT_SCALE = 2;

    private OpponentHud() {
    }

    public static void render(GuiGraphicsExtractor graphics, Font font) {
        if (Session.isActive() && Session.racers().size() >= 3) {
            renderPlayers(graphics, font, Session.racers());
            return;
        }
        String name = opponentName();
        if (name.isEmpty()) return;

        OpponentCard.request(name);

        MojangAuth.Profile held = shownRecord(OpponentCard.profileOf(name));
        Racer racer = racerNamed(name);
        List<Line> run = runLines(name, racer);

        Line status = statusLine(name, racer);
        float shrink = HudCard.shrink();
        int x = UiScale.guiWidth(graphics) - HudCard.MARGIN - HudCard.WIDTH;
        int y = HudCard.MARGIN;
        int kept = HudCard.SHRUNK_HEIGHT + statusHeight(status);
        HudCard.begin(graphics, x, y, HudCard.WIDTH,
                HudCard.spring(measureHeight(held, status, run), kept, shrink),
                HudCard.RADIUS);

        int cursor = y + HudCard.topPad(shrink);
        cursor = drawWho(graphics, font, x, cursor, name, held);
        cursor = drawStatus(graphics, font, x, cursor, status);
        if (held != null) cursor = drawStats(graphics, font, x, cursor, held);
        drawRun(graphics, font, x, cursor, run);

        HudCard.end(graphics);
    }

    private static MojangAuth.Profile shownRecord(MojangAuth.Profile held) {
        if (held != null || OpponentCard.isLoading()) return held;
        MojangAuth.Profile fresh = new MojangAuth.Profile();
        fresh.rank = "unranked";
        fresh.placed = false;
        RankedApi.Config config = RankedApi.cachedConfig();
        fresh.placementMatches = config != null && config.placementMatches > 0
                ? config.placementMatches : 5;
        return fresh;
    }

    private static final int HEAD = 16;

    private static final int MOST_ROWS = 8;

    private static final int ROW_GAP = 4;

    private static void renderPlayers(GuiGraphicsExtractor graphics, Font font, List<Racer> racers) {
        List<Racer> order = new ArrayList<>(racers);
        order.sort(java.util.Comparator.comparingInt(OpponentHud::standing));

        int visible = Math.min(order.size(), MOST_ROWS);
        int viewHeight = HEAD * visible + ROW_GAP * (visible - 1);
        int listHeight = HEAD * order.size() + ROW_GAP * (order.size() - 1);

        int finished = 0;
        for (Racer racer : racers) if (racer.status == Racer.Status.FINISHED) finished++;

        float shrink = HudCard.shrink();
        int x = UiScale.guiWidth(graphics) - HudCard.MARGIN - HudCard.WIDTH;
        int y = HudCard.MARGIN;
        int full = HudCard.PAD + HudCard.ICON + HudCard.GAP + viewHeight + HudCard.PAD;
        HudCard.begin(graphics, x, y, HudCard.WIDTH,
                HudCard.spring(full, HudCard.SHRUNK_HEIGHT, shrink), HudCard.RADIUS);

        int left = x + HudCard.PAD;
        int right = x + HudCard.WIDTH - HudCard.PAD;

        int top = y + HudCard.topPad(shrink) + (HudCard.ICON - HudCard.ROW * 2) / 2;
        graphics.text(font, HudCard.bold(Component.translatable("vivet.hud.players")), left,
                HudCard.textY(top), Theme.TEXT);
        graphics.text(font, Component.translatable("vivet.hud.players.finished", finished,
                racers.size()), left, HudCard.textY(top + HudCard.ROW),
                finished > 0 ? Theme.SUCCESS : Theme.TEXT_MUTED);

        int viewTop = y + HudCard.topPad(shrink) + HudCard.ICON + HudCard.GAP;

        int scrolled = Marquee.offsetFor(listHeight - viewHeight);
        Clip.on(graphics, left, viewTop, right, viewTop + viewHeight);
        int cursor = viewTop - scrolled;
        for (Racer racer : order) {
            if (cursor + HEAD > viewTop && cursor < viewTop + viewHeight) {
                drawPlayerRow(graphics, font, left, right, cursor, racer);
            }
            cursor += HEAD + ROW_GAP;
        }
        Clip.off(graphics);
        HudCard.end(graphics);
    }

    private static int standing(Racer racer) {
        if (racer.status == Racer.Status.FINISHED) {
            return racer.centis > 0 ? racer.centis : Time.toCentis(racer.seconds);
        }
        return racer.status == Racer.Status.RACING ? Integer.MAX_VALUE - 1 : Integer.MAX_VALUE;
    }

    private static void drawPlayerRow(GuiGraphicsExtractor graphics, Font font, int left, int right,
                                      int top, Racer racer) {
        boolean you = Session.isLocalName(racer.name);
        String uuid = Session.accountIdOf(racer.name);
        if (PlayerHead.canDraw(uuid)) {
            PlayerHead.draw(graphics, racer.name, uuid, left, top, HEAD);
        } else {
            Theme.roundedRect(graphics, left, top, HEAD, HEAD, Theme.PANEL_RAISED);
        }

        String said;
        int color;
        if (racer.status == Racer.Status.FINISHED) {
            said = Time.formatPrecise(racer.centis > 0 ? racer.centis : Time.toCentis(racer.seconds));
            color = Theme.SUCCESS;
        } else if (racer.isDone()) {
            said = racer.statusText();
            color = Theme.DANGER;
        } else {
            said = racer.milestones.isEmpty() ? ""
                    : HudCard.sentence(racer.milestones.get(racer.milestones.size() - 1));
            color = Theme.TEXT_MUTED;
        }

        int textY = Theme.textTop(top, HEAD);
        int nameX = left + HEAD + 6;
        int saidRoom = Math.min(font.width(said), (right - nameX) / 2);
        if (saidRoom > 0) Marquee.drawLeft(graphics, font, said, right - saidRoom, textY, saidRoom, color);
        NameLabel.drawTaggedScrolling(graphics, font, NameLabel.of(racer.name), racer.name, nameX,
                textY, right - nameX - saidRoom - (saidRoom > 0 ? 8 : 0),
                you ? Theme.TEXT : racer.isDone() && racer.status != Racer.Status.FINISHED
                        ? Theme.TEXT_FAINT : Theme.TEXT_MUTED);
    }

    private static int drawWho(GuiGraphicsExtractor graphics, Font font, int x, int y, String name,
                               MojangAuth.Profile held) {
        int left = x + HudCard.PAD;
        int right = x + HudCard.WIDTH - HudCard.PAD;

        String uuid = accountIdOf(name, held);
        if (uuid != null) {
            PlayerHead.draw(graphics, name, uuid, left, y, HudCard.ICON);
        } else {
            Theme.roundedRect(graphics, left, y, HudCard.ICON, HudCard.ICON, Theme.PANEL_RAISED);
        }

        int emblemLeft = right;
        if (held != null) {
            emblemLeft = right - EMBLEM;
            int top = y + (HudCard.ICON - EMBLEM) / 2;
            Wardrobe.Item worn = Session.isRanked() || held.emblem == null || held.emblem.isEmpty()
                    ? null : Wardrobe.item(held.emblem);
            if (worn != null) {
                Cosmetics.ready(worn);
                Cosmetics.draw(graphics, font, worn, emblemLeft, top, EMBLEM, EMBLEM,
                        System.currentTimeMillis(), true, false, Ranks.displayRank(held));
            } else {
                RankEmblem.drawCompact(graphics, emblemLeft + EMBLEM / 2, top + EMBLEM / 2,
                        Ranks.displayRank(held), held.placed);
            }
        }

        int textX = left + HudCard.ICON + 10;
        int room = emblemLeft - 8 - textX;
        int top = y + (HudCard.ICON - HudCard.ROW * 2) / 2;

        NameLabel.drawTaggedScrolling(graphics, font, NameLabel.of(name), name, textX,
                HudCard.textY(top), room, Theme.TEXT);

        Line standing = standingLine(held);
        Marquee.drawLeft(graphics, font, standing.text(), textX,
                HudCard.textY(top + HudCard.ROW), room, standing.color());

        return y + HudCard.ICON;
    }

    private record Line(String text, String right, int color, boolean strong) {
        Line(String text, int color) {
            this(text, "", color, false);
        }
    }

    private static Line standingLine(MojangAuth.Profile held) {
        if (held == null) {
            return new Line(Component.translatable(OpponentCard.isLoading()
                    ? "vivet.hud.looking_up" : "vivet.hud.no_record").getString(), Theme.TEXT_FAINT);
        }

        if (!held.placed) {
            return new Line(Component.translatable("vivet.hud.unranked").getString(), Theme.TEXT_MUTED);
        }
        String rank = Ranks.displayRank(held);
        return new Line(Ranks.nameOf(rank), HudCard.readable(Ranks.colorOf(rank)));
    }

    private static int drawStats(GuiGraphicsExtractor graphics, Font font, int x, int y,
                                 MojangAuth.Profile held) {
        int top = y + HudCard.GAP;
        int left = x + HudCard.PAD;
        int cell = HudCard.inner() / 3;

        String[][] cells = {
                held.placed
                        ? new String[]{Component.translatable("vivet.hud.stat.elo").getString(),
                                held.rating == null ? "?" : String.valueOf(held.rating)}
                        : new String[]{Component.translatable("vivet.hud.stat.placements").getString(),
                                held.placementGames + "/" + held.placementMatches},
                {Component.translatable("vivet.hud.stat.wins").getString(), String.valueOf(held.wins)},
                {Component.translatable("vivet.hud.stat.losses").getString(), String.valueOf(held.losses)},
        };

        Component middle = Component.literal(cells[1][1]);
        int middleWidth = Math.max(font.width(cells[1][0]),
                BigText.width(font, middle, BigText.fit(font, middle, cell - 6, STAT_SCALE)));
        int side = (HudCard.inner() - middleWidth) / 2 - 8;
        for (int i = 0; i < cells.length; i++) {
            int room = i == 1 ? cell - 6 : side;
            Component number = Component.literal(cells[i][1]);
            int scale = BigText.fit(font, number, room, STAT_SCALE);
            int width = Math.max(Math.min(font.width(cells[i][0]), room),
                    BigText.width(font, number, scale));
            int cx = i == 0 ? left
                    : i == 1 ? left + (HudCard.inner() - width) / 2
                    : left + HudCard.inner() - width;
            Marquee.drawLeft(graphics, font, cells[i][0], cx, HudCard.textY(top), room,
                    Theme.TEXT_MUTED);
            BigText.draw(graphics, font, number, cx, top + HudCard.ROW + 2, Theme.TEXT, scale, 0);
        }
        int cursor = top + HudCard.ROW + 2 + BigText.height(STAT_SCALE);

        Line streak = streakLine(held);
        if (streak != null) {
            cursor += 6;
            graphics.text(font, HudCard.bold(streak.text()), left, HudCard.textY(cursor),
                    streak.color());
            cursor += HudCard.ROW;
        }
        return cursor;
    }

    private static int statsHeight(MojangAuth.Profile held) {
        if (held == null) return 0;
        int height = HudCard.GAP + HudCard.ROW + 2 + BigText.height(STAT_SCALE);
        if (streakLine(held) != null) height += 6 + HudCard.ROW;
        return height;
    }

    private static Line streakLine(MojangAuth.Profile held) {
        if (held.abandonStreak >= 2) {
            return new Line(Component.translatable("vivet.hud.leaves").getString(), Theme.DANGER);
        }
        if (held.streak > 0) {
            return new Line(Component.translatable("vivet.hud.streak.win", held.streak).getString(),
                    Theme.WARNING);
        }
        if (held.streak < 0) {
            return new Line(Component.translatable("vivet.hud.streak.loss", -held.streak).getString(),
                    Theme.TEXT_FAINT);
        }
        return null;
    }

    private static Line statusLine(String name, Racer racer) {
        if (racer == null) return null;
        int awaySeconds = Session.awaySecondsLeft();
        if (name.equals(Session.awayName()) && awaySeconds >= 0) {
            return new Line(Component.translatable("vivet.hud.giving_up_in",
                    Time.format(awaySeconds)).getString(), "", Theme.WARNING, true);
        }
        if (racer.status == Racer.Status.FINISHED) {
            return new Line(Component.translatable("vivet.hud.finished").getString(),
                    Time.formatPrecise(racer.centis > 0 ? racer.centis : Time.toCentis(racer.seconds)),
                    Theme.SUCCESS, true);
        }
        if (racer.isDone()) return new Line(racer.statusText(), "", Theme.DANGER, true);
        return null;
    }

    private static int drawStatus(GuiGraphicsExtractor graphics, Font font, int x, int y,
                                  Line status) {
        if (status == null) return y;
        int top = y + HudCard.GAP;
        int textY = HudCard.textY(top);
        int right = x + HudCard.WIDTH - HudCard.PAD;
        int rightWidth = font.width(status.right());
        if (rightWidth > 0) {
            graphics.text(font, HudCard.bold(status.right()), right - font.width(HudCard.bold(status.right())),
                    textY, status.color());
        }
        Marquee.drawLeft(graphics, font, HudCard.bold(status.text()), x + HudCard.PAD, textY,
                HudCard.inner() - rightWidth - 10, status.color());
        return top + HudCard.ROW;
    }

    private static int statusHeight(Line status) {
        return status == null ? 0 : HudCard.GAP + HudCard.ROW;
    }

    private static List<Line> runLines(String name, Racer racer) {
        List<Line> lines = new ArrayList<>();
        if (racer == null) return lines;

        int shown = 0;
        for (int i = racer.milestones.size() - 1; i >= 0 && shown < FEED; i--, shown++) {
            int at = i < racer.milestoneCentis.size() ? racer.milestoneCentis.get(i) : -1;
            lines.add(new Line(HudCard.sentence(racer.milestones.get(i)),
                    at >= 0 ? Time.format(Time.toSeconds(at)) : "",
                    shown == 0 ? Theme.TEXT : Theme.TEXT_MUTED, false));
        }
        return lines;
    }

    private static void drawRun(GuiGraphicsExtractor graphics, Font font, int x, int y,
                                List<Line> lines) {
        if (lines.isEmpty()) return;
        int left = x + HudCard.PAD;
        int right = x + HudCard.WIDTH - HudCard.PAD;
        int cursor = HudCard.heading(graphics, font, Component.translatable("vivet.hud.progress"),
                left, y + HudCard.GAP);

        for (Line line : lines) {
            int textY = HudCard.textY(cursor);
            int rightWidth = font.width(line.right());
            if (rightWidth > 0) {
                graphics.text(font, Component.literal(line.right()), right - rightWidth, textY,
                        line.strong() ? line.color() : Theme.TEXT_FAINT);
            }
            Component text = line.strong() ? HudCard.bold(line.text())
                    : Component.literal(line.text());
            Marquee.drawLeft(graphics, font, text, left, textY,
                    HudCard.inner() - rightWidth - (rightWidth > 0 ? 8 : 0), line.color());
            cursor += HudCard.ROW;
        }
    }

    private static int runHeight(List<Line> lines) {
        return lines.isEmpty() ? 0 : HudCard.GAP + HudCard.ROW + 4 + HudCard.ROW * lines.size();
    }

    private static int measureHeight(MojangAuth.Profile held, Line status, List<Line> run) {
        return HudCard.PAD + HudCard.ICON + statusHeight(status) + statsHeight(held) + runHeight(run)
                + HudCard.PAD;
    }

    private static String accountIdOf(String name, MojangAuth.Profile held) {
        if (held != null && PlayerHead.canDraw(held.uuid)) return held.uuid;

        String fromRoom = Session.accountIdOf(name);
        return PlayerHead.canDraw(fromRoom) ? fromRoom : null;
    }

    private static String opponentName() {
        if (!Session.isActive()) return "";

        for (Racer racer : Session.racers()) {
            if (!Session.isLocalName(racer.name)) return racer.name;
        }
        return "";
    }

    private static Racer racerNamed(String name) {
        for (Racer racer : Session.racers()) {
            if (racer.name.equals(name)) return racer;
        }
        return null;
    }
}
