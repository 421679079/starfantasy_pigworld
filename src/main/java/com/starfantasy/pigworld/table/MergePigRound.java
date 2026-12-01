package com.starfantasy.pigworld.table;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.jbox2d.collision.shapes.CircleShape;
import org.jbox2d.collision.shapes.PolygonShape;
import org.jbox2d.common.Vec2;
import org.jbox2d.dynamics.*;

/** Physics in board coordinates, with 34 board units per Box2D meter. */
public final class MergePigRound {
    public static final int LEFT = 7, RIGHT = 327, WIDTH = 334, HEIGHT = 559;
    public static final int FLOOR = 550, LINE = 83, SPAWN_Y = 39;
    private static final float UNIT = 34, DT = 1f / 120;
    private static final float[] DIAMETERS = {11.5f,15.6f,17.2f,22.1f,26.4f,27.8f,37.2f,44.4f,44.6f,58.8f};

    public record Piece(int id, int level, float x, float y, float angle) {}
    public record Merge(int level, float x, float y) {}
    private static final class Ball {
        final int id, level;
        final float r;
        final Body body;
        boolean landed;
        Ball(int id, int level, Body body) {
            this.id = id;
            this.level = level;
            this.body = body;
            r = radius(level);
        }
        float x() { return body.getPosition().x * UNIT; }
        float y() { return body.getPosition().y * UNIT; }
        void land() {
            if (landed) return;
            landed = true;
            body.setGravityScale(1);
            body.setLinearDamping(.085f);
        }
    }
    private record Pair(Ball a, Ball b) {}

    private final World world = new World(new Vec2(0, 20));
    private final RandomSource random;
    private final LinkedHashMap<Integer, Ball> balls = new LinkedHashMap<>();
    private final List<Pair> contacts = new ArrayList<>();
    private final List<Merge> merges = new ArrayList<>();
    private int nextId, cooldown, current, stars;
    private boolean crossed;

    MergePigRound(RandomSource random) {
        this.random = random;
        current = draw();
        Body walls = world.createBody(new BodyDef());
        wall(walls, WIDTH / 2f, FLOOR + 20, WIDTH + 100, 40, true);
        wall(walls, LEFT - 20, HEIGHT / 2f - 60, 40, HEIGHT + 200, false);
        wall(walls, RIGHT + 20, HEIGHT / 2f - 60, 40, HEIGHT + 200, false);
    }

    private static void wall(Body body, float x, float y, float w, float h, boolean floor) {
        var shape = new PolygonShape();
        shape.setAsBox(w / (2 * UNIT), h / (2 * UNIT), new Vec2(x / UNIT, y / UNIT), 0);
        var f = body.createFixture(shape, 0);
        f.setFriction(.45f);
        f.setRestitution(.12f);
        f.setUserData(floor);
    }

    public static float radius(int level) {
        int count = DIAMETERS.length;
        float pct = level <= count ? DIAMETERS[level - 1] : DIAMETERS[count - 1] + 8 * (level - count);
        return (RIGHT - LEFT) * pct / 200;
    }

    public static float aim(int level, float x) {
        float r = radius(level) + 1;
        return Mth.clamp(x, LEFT + r, RIGHT - r);
    }

    private int draw() { return 1 + random.nextInt(3); }
    int current() { return current; }
    int stars() { return stars; }
    boolean crossed() { return crossed; }
    boolean ready() { return cooldown == 0 && !crossed; }

    boolean drop(float x) {
        if (!ready()) return false;
        Ball ball = add(current, aim(current, x), SPAWN_Y, false);
        ball.body.setLinearVelocity(new Vec2(0, 2.2f));
        current = draw();
        cooldown = 33; // 0.27 seconds, rounded to a whole physics step
        return true;
    }

    private Ball add(int level, float x, float y, boolean landed) {
        var def = new BodyDef();
        def.type = BodyType.DYNAMIC;
        def.position.set(x / UNIT, y / UNIT);
        def.bullet = true;
        def.gravityScale = 4;
        def.linearDamping = .17f;
        def.angularDamping = .46f;
        Body body = world.createBody(def);
        Ball ball = new Ball(++nextId, level, body);
        var circle = new CircleShape();
        circle.m_radius = ball.r / UNIT;
        var f = body.createFixture(circle, 1);
        f.setFriction(.48f);
        f.setRestitution(.13f);
        body.setUserData(ball);
        if (landed) ball.land();
        balls.put(ball.id, ball);
        return ball;
    }

    void step() {
        if (crossed) return;
        if (cooldown > 0) cooldown--;
        world.step(DT, 8, 4);
        contacts.clear();
        for (var c = world.getContactList(); c != null; c = c.getNext()) {
            if (!c.isTouching()) continue;
            var fa = c.getFixtureA();
            var fb = c.getFixtureB();
            Ball a = (Ball)fa.getBody().getUserData(), b = (Ball)fb.getBody().getUserData();
            if (a != null && b != null) contacts.add(new Pair(a, b));
            else if (Boolean.TRUE.equals(fa.getUserData())) b.land();
            else if (Boolean.TRUE.equals(fb.getUserData())) a.land();
        }
        for (Ball ball : balls.values()) keepInside(ball);
        // A group touching in midair becomes supported together when its lowest ball lands.
        boolean changed;
        do {
            changed = false;
            for (Pair pair : contacts) {
                if (pair.a.landed == pair.b.landed) continue;
                (pair.a.landed ? pair.b : pair.a).land();
                changed = true;
            }
        } while (changed);
        for (Ball ball : balls.values()) checkLine(ball);
        for (Pair pair : contacts) {
            Ball a = pair.a, b = pair.b;
            if (a.level == b.level && balls.containsKey(a.id) && balls.containsKey(b.id)) merge(a, b);
        }
    }

    private void keepInside(Ball b) {
        float x = clampInside(b.x(), b.r), y = Math.min(b.y(), FLOOR - b.r);
        if (Math.abs(x - b.x()) < .6f && b.y() - y < .6f) return;
        Vec2 v = b.body.getLinearVelocity().clone();
        if ((x - b.x()) * v.x < 0) v.x = 0;
        if (y < b.y()) {
            if (v.y > 0) v.y = 0;
            b.land();
        }
        b.body.setTransform(new Vec2(x / UNIT, y / UNIT), b.body.getAngle());
        b.body.setLinearVelocity(v);
    }

    private static float clampInside(float x, float r) {
        return 2 * r >= RIGHT - LEFT ? WIDTH / 2f : Mth.clamp(x, LEFT + r, RIGHT - r);
    }

    private void checkLine(Ball ball) { if (ball.landed && ball.y() - ball.r <= LINE + .02f) crossed = true; }

    private void merge(Ball a, Ball b) {
        int level = a.level + 1;
        float r = radius(level);
        float x = clampInside((a.x() + b.x()) / 2, r), y = Math.min((a.y() + b.y()) / 2, FLOOR - r);
        Vec2 velocity = a.body.getLinearVelocity().add(b.body.getLinearVelocity()).mulLocal(.5f);
        float spin = (a.body.getAngularVelocity() + b.body.getAngularVelocity()) / 2;
        balls.remove(a.id);
        balls.remove(b.id);
        world.destroyBody(a.body);
        world.destroyBody(b.body);
        Ball merged = add(level, x, y, a.landed || b.landed);
        merged.body.setLinearVelocity(velocity);
        merged.body.setAngularVelocity(spin);
        stars = Math.max(stars, level >= 8 ? 3 : level >= 6 ? 2 : level >= 5 ? 1 : 0);
        merges.add(new Merge(level, x, y));
        checkLine(merged);
    }

    List<Piece> pieces() {
        return balls.values().stream().map(b -> new Piece(b.id, b.level, b.x(), b.y(), b.body.getAngle())).toList();
    }
    List<Merge> takeMerges() {
        if (merges.isEmpty()) return List.of();
        var events = List.copyOf(merges);
        merges.clear();
        return events;
    }
}
