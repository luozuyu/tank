package com.company.game01;

import cn.hutool.core.convert.Convert;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.setting.dialect.Props;
import lombok.Getter;
import lombok.Setter;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static com.company.game01.GameUtil.*;

/**
 * 地图
 */
@Getter
public class GameMap {
    private static final int X = Tank.RADIUS << 1; // 地图坐标
    private static final int Y = (Tank.RADIUS << 2) + GameFrame.TOP;
    private static final int WIDTH = FRAME_WIDTH - X; // 地图尺寸
    private static final int HEIGHT = FRAME_HEIGHT - Y;

    private static final int HOUSE_X = FRAME_WIDTH - MapTile.TILE_W * 3 >> 1;
    private static final int HOUSE_Y = FRAME_HEIGHT - (MapTile.TILE_W << 1) - GameFrame.TOP;

    private static final List<MapTile> TILE_LIST = new ArrayList<>(150);
    private static final byte[] Tile_TYPE = {MapTile.TYPE_NORMAL, MapTile.TYPE_COVER, MapTile.TYPE_HARD};
    private static final ObjectPool<MapTile> TILE_POOL = new ObjectPool<>(MapTile::new, 150, 200);

    private byte enemyCount = 8;

    public GameMap(int level) {
        initMap(level);
    }

    public void initMap(int level) {
        if (!TILE_LIST.isEmpty()) {
            TILE_LIST.forEach(TILE_POOL::ret);
            TILE_LIST.clear();
        }
        if (level < 4) {
            loadLevel(level);
        } else {
            for (int j = 0; j < 50; j++) {
                int x = RandomUtil.randomInt(X, X + WIDTH - (MapTile.TILE_W << 1));
                int y = RandomUtil.randomInt(Y, Y + HEIGHT - (MapTile.TILE_W << 2));
                if (isCollide(x, y)) {
                    j--;
                    continue;
                }
                TILE_LIST.add(TILE_POOL.get().rebuild(x, y, Tile_TYPE[RandomUtil.randomInt(Tile_TYPE.length)]));
            }
        }
        addHouse();
    }

    private void loadLevel(int level) { // 根据配置文件，动态加载地图元素
        Props props = Props.getProp("level/" + level + ".properties");
        this.enemyCount = props.getByte("enemyCount");
        byte invokeCount = props.getByte("invokeCount");
        String method = props.getStr("method");
        for (int i = 0; i < invokeCount; i++) {
            String[] arr = props.getStr("p" + i).split(",");
            int[] params = new int[arr.length];
            if (!"addRect".equals(method)) {
                params[0] = X + Convert.toInt(arr[0]) * MapTile.TILE_W;
                params[1] = Y + Convert.toInt(arr[1]) * MapTile.TILE_W;
                params[3] = Convert.toInt(arr[3]);
                params[4] = (int) (Convert.toDouble(arr[4]) * MapTile.TILE_W);
                if ("addRow".equals(method)) {
                    params[2] = WIDTH;
                    addRow(params);
                } else {
                    params[2] = HEIGHT;
                    addCol(params);
                }
            } else {
                params[0] = X + Convert.toInt(arr[0]) * MapTile.TILE_W;
                params[1] = Y;
                params[2] = FRAME_WIDTH - MapTile.TILE_W;
                params[3] = FRAME_HEIGHT - MapTile.TILE_W;
                params[4] = Integer.parseInt(arr[4]);
                params[5] = (int) (Convert.toDouble(arr[5]) * MapTile.TILE_W);
                addRect(params);
            }
        }
    }

    /**
     * 添加一行地图元素
     */
    private void addRow(int... params) {
        int startX = params[0], y = params[1], endX = params[2], type = params[3], dis = params[4];
        int count = (int) Math.ceil((endX - startX) * 1.0 / (MapTile.TILE_W + dis));
        for (int i = 0; i < count; i++) {
            TILE_LIST.add(TILE_POOL.get().rebuild(startX + i * (MapTile.TILE_W + dis), y, (byte) type));
        }
    }

    /**
     * 添加一列地图元素
     */
    private void addCol(int... params) {
        int x = params[0], startY = params[1], endY = params[2], type = params[3], dis = params[4];
        int count = (endY - startY) / (MapTile.TILE_W + dis);
        for (int i = 0; i < count; i++) {
            TILE_LIST.add(TILE_POOL.get().rebuild(x, startY + i * (MapTile.TILE_W + dis), (byte) type));
        }
    }

    private void addRect(int... params) {
        int startX = params[0], startY = params[1], endX = params[2], endY = params[3], type = params[4], dis = params[5];
        int count = (endY - startY) / (MapTile.TILE_W + dis);
        for (int i = 0; i < count; i++) {
            addRow(startX, startY + i * (MapTile.TILE_W + dis), endX, type, dis);
        }
    }

    private void addHouse() {
        TILE_LIST.add(TILE_POOL.get().rebuild(HOUSE_X, HOUSE_Y, MapTile.TYPE_NORMAL));
        TILE_LIST.add(TILE_POOL.get().rebuild(HOUSE_X + MapTile.TILE_W, HOUSE_Y, MapTile.TYPE_NORMAL));
        TILE_LIST.add(TILE_POOL.get().rebuild(HOUSE_X + (MapTile.TILE_W << 1), HOUSE_Y, MapTile.TYPE_NORMAL));
        TILE_LIST.add(TILE_POOL.get().rebuild(HOUSE_X + (MapTile.TILE_W << 1), HOUSE_Y + MapTile.TILE_W, MapTile.TYPE_NORMAL));
        TILE_LIST.add(TILE_POOL.get().rebuild(HOUSE_X, HOUSE_Y + MapTile.TILE_W, MapTile.TYPE_NORMAL));
        TILE_LIST.add(TILE_POOL.get().rebuild(HOUSE_X + MapTile.TILE_W, HOUSE_Y + MapTile.TILE_W, MapTile.TYPE_HOUSE));
    }

    public void draw(Graphics g) {
        for (int i = 0; i < TILE_LIST.size(); i++) {
            MapTile tile = TILE_LIST.get(i);
            if (tile.isVisible()) {
                if (tile.getType() != MapTile.TYPE_COVER) tile.draw(g);
            } else {
                TILE_LIST.remove(tile);
                TILE_POOL.ret(tile);
            }
        }
    }

    public void drawCover(Graphics g) {
        for (MapTile tile : TILE_LIST) {
            if (tile.getType() == MapTile.TYPE_COVER) tile.draw(g); // 后绘制遮挡元素
        }
    }

    /**
     * 判断元素是否重叠
     */
    private boolean isCollide(int x, int y) {
        for (MapTile tile : GameMap.TILE_LIST) {
            if (isTouch(tile.getX(), tile.getY(), MapTile.TILE_W, x, y)) return true;
        }
        return false;
    }

    /**
     * 判断子弹击中元素
     */
    public void isHitTiles(List<Bullet> bullets) {
        for (Bullet bullet : bullets) {
            for (MapTile tile : TILE_LIST) {
                if (bullet.getRect().intersects(tile.getRect())) {
                    switch (tile.getType()) {
                        case MapTile.TYPE_NORMAL:
                            bullet.setVisible(false);
                            tile.setVisible(false);
                            break;
                        case MapTile.TYPE_HOUSE:
                            Boom boom = GameFrame.BOOM_POOL.get().rebuild(tile.getX() + 10, tile.getY());
                            GameFrame.BOOM_LIST.add(boom);
                            bullet.setVisible(false);
                            tile.setVisible(false);
                            GameFrame.EXECUTOR_SERVICE.schedule(() -> {
                                GameFrame.gameState = GAME_STATE_LOST;
                            }, 3, TimeUnit.SECONDS);
                            return;
                        case MapTile.TYPE_COVER:
                            break;
                        case MapTile.TYPE_HARD:
                            bullet.setVisible(false);
                            break;
                    }
                }
            }
        }
    }

    /**
     * 判断坦克碰撞砖块
     */
    public void isCollideTank(Tank tank) {
        Rectangle rect = tank.getRect();
        for (MapTile tile : TILE_LIST) {
            if (tile.getType() != MapTile.TYPE_COVER && rect.intersects(tile.getRect())) {
                tank.back();
                return;
            }
        }
    }

    /**
     * 地图元素块
     */
    @Getter
    @Setter
    private static class MapTile {
        private static final Image[] IMAGES = {
                getImage("/static/tile.png"),   // 砖块
                getImage("/static/house.gif"),  // 鸟巢
                getImage("/static/cover.gif"),  // 草地
                getImage("/static/hard.gif")    // 石头
        };
        public static final byte TILE_W = 40;
        public static final byte TYPE_NORMAL = 0;
        public static final byte TYPE_HOUSE = 1;
        public static final byte TYPE_COVER = 2;
        public static final byte TYPE_HARD = 3;

        private int x, y;
        private byte type;
        private boolean visible = true;

        public MapTile() {
        }

        public MapTile rebuild(int x, int y, byte type) {
            this.x = x;
            this.y = y;
            this.type = type;
            this.visible = true;
            return this;
        }

        public void draw(Graphics g) {
            g.drawImage(IMAGES[type], x, y, null);
        }

        private final Rectangle rectangle = new Rectangle();

        public Rectangle getRect() {
            rectangle.x = x;
            rectangle.y = y;
            rectangle.width = TILE_W;
            rectangle.height = TILE_W;
            return rectangle;
        }
    }
}
