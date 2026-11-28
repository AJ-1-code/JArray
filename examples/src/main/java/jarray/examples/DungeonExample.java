package jarray.examples;

import jarray.DataType;
import jarray.JArray;

/**
 * A small dungeon map, written twice: once with plain Java arrays ({@link WithArrays}) and once with a JArray
 * ({@link WithJArray}). Both are written the way a person would write them, not for speed. Run {@link #main} to see
 * that they draw exactly the same dungeon and give exactly the same answers.
 *
 * Tiles: '#' wall, '.' floor, 'T' treasure, '@' the player.
 */
public final class DungeonExample {

    private DungeonExample() {}

    /** Everything a dungeon can do. Both versions below do all of it. */
    public interface Dungeon {
        void carve(int x, int y, int width, int height);      // turn a rectangle of wall into floor
        void place(int x, int y, char thing);                 // put a 'T' or '@' on one tile
        void stamp(String[] picture, int x, int y);           // paste a little picture (a prefab room) onto the map
        int countTreasure();                                  // how many 'T' are on the map?
        int[] findPlayer();                                   // {x, y} of the '@'
        int[] reachable();                                    // from the player: {floor tiles reachable, treasures reachable}
        String viewAround(int x, int y);                      // the 11 x 7 piece of the map around (x, y)
        String draw();                                        // the whole map as text
    }

    public static final int WIDTH = 40, HEIGHT = 15;
    public static final String[] VAULT = {"#####", "#TTT#", "##.##"};

    /** Builds the same level in either version. */
    public static void buildLevel(Dungeon d) {
        d.carve(2, 2, 10, 5);        // room A
        d.carve(22, 2, 12, 6);       // room B
        d.carve(8, 9, 14, 4);        // room C
        d.carve(12, 4, 10, 1);       // corridor A - B
        d.carve(6, 7, 1, 3);         // corridor A - C (going down)
        d.carve(6, 9, 3, 1);         // corridor A - C (going right)
        d.carve(30, 10, 6, 3);       // room D, with no way in
        d.stamp(VAULT, 14, 0);       // a sealed vault in the top wall
        d.place(4, 3, 'T');
        d.place(30, 5, 'T');
        d.place(15, 11, 'T');
        d.place(20, 10, 'T');
        d.place(33, 11, 'T');        // in room D, so the player cannot get it
        d.place(3, 3, '@');
    }

    //  Version 1: plain Java arrays
    public static final class WithArrays implements Dungeon {

        private final char[][] map;             // map[y][x]

        public WithArrays() {
            map = new char[HEIGHT][WIDTH];
            for (int y = 0; y < HEIGHT; y++) {
                for (int x = 0; x < WIDTH; x++) {
                    map[y][x] = '#';
                }
            }
        }

        public void carve(int x, int y, int width, int height) {
            for (int row = y; row < y + height; row++) {
                for (int col = x; col < x + width; col++) {
                    map[row][col] = '.';
                }
            }
        }

        public void place(int x, int y, char thing) {
            map[y][x] = thing;
        }

        public void stamp(String[] picture, int x, int y) {
            for (int row = 0; row < picture.length; row++) {
                for (int col = 0; col < picture[row].length(); col++) {
                    map[y + row][x + col] = picture[row].charAt(col);
                }
            }
        }

        public int countTreasure() {
            int count = 0;
            for (int y = 0; y < HEIGHT; y++) {
                for (int x = 0; x < WIDTH; x++) {
                    if (map[y][x] == 'T') {
                        count++;
                    }
                }
            }
            return count;
        }

        public int[] findPlayer() {
            for (int y = 0; y < HEIGHT; y++) {
                for (int x = 0; x < WIDTH; x++) {
                    if (map[y][x] == '@') {
                        return new int[]{x, y};
                    }
                }
            }
            return null;
        }

        public int[] reachable() {
            int[] player = findPlayer();
            boolean[][] seen = new boolean[HEIGHT][WIDTH];
            int[] totals = new int[2];
            walk(player[0], player[1], seen, totals);
            return totals;
        }

        private void walk(int x, int y, boolean[][] seen, int[] totals) {
            if (x < 0 || y < 0 || x >= WIDTH || y >= HEIGHT) return;
            if (seen[y][x] || map[y][x] == '#') return;
            seen[y][x] = true;
            totals[0]++;
            if (map[y][x] == 'T') totals[1]++;
            walk(x + 1, y, seen, totals);
            walk(x - 1, y, seen, totals);
            walk(x, y + 1, seen, totals);
            walk(x, y - 1, seen, totals);
        }

        public String viewAround(int x, int y) {
            int left = Math.max(0, Math.min(WIDTH - 11, x - 5));
            int top = Math.max(0, Math.min(HEIGHT - 7, y - 3));
            String text = "";
            for (int row = top; row < top + 7; row++) {
                text = text + new String(map[row], left, 11) + "\n";
            }
            return text;
        }

        public String draw() {
            String text = "";
            for (int y = 0; y < HEIGHT; y++) {
                text = text + new String(map[y]) + "\n";
            }
            return text;
        }
    }

    //  Version 2: a JArray
    public static final class WithJArray implements Dungeon {

        private final JArray map;               // 2-D array of chars: rows are y, columns are x

        public WithJArray() {
            map = JArray.filled('#', HEIGHT, WIDTH);
        }

        public void carve(int x, int y, int width, int height) {
            map.slice(0, y, y + height).slice(1, x, x + width).fill('.');
        }

        public void place(int x, int y, char thing) {
            map.setAt(y, x, thing);
        }

        public void stamp(String[] picture, int x, int y) {
            JArray pic = JArray.fromArray(String.join("", picture).toCharArray()).reshape(picture.length, picture[0].length());
            map.slice(0, y, y + picture.length).slice(1, x, x + picture[0].length()).copyFrom(pic);
        }

        public int countTreasure() {
            return map.count('T');
        }

        public int[] findPlayer() {
            int flat = map.indexOf('@');
            return new int[]{flat % WIDTH, flat / WIDTH};
        }

        public int[] reachable() {
            int[] player = findPlayer();
            JArray seen = JArray.zeros(DataType.BOOLEAN, HEIGHT, WIDTH);
            int[] totals = new int[2];
            walk(player[0], player[1], seen, totals);
            return totals;
        }

        private void walk(int x, int y, JArray seen, int[] totals) {
            if (x < 0 || y < 0 || x >= WIDTH || y >= HEIGHT) return;
            if (seen.getBoolean(y, x) || map.getChar(y, x) == '#') return;
            seen.setAt(y, x, true);
            totals[0]++;
            if (map.getChar(y, x) == 'T') totals[1]++;
            walk(x + 1, y, seen, totals);
            walk(x - 1, y, seen, totals);
            walk(x, y + 1, seen, totals);
            walk(x, y - 1, seen, totals);
        }

        public String viewAround(int x, int y) {
            int left = Math.max(0, Math.min(WIDTH - 11, x - 5));
            int top = Math.max(0, Math.min(HEIGHT - 7, y - 3));
            JArray piece = map.slice(0, top, top + 7).slice(1, left, left + 11);
            String text = "";
            for (int row = 0; row < 7; row++) {
                text = text + new String(piece.select(0, row).toCharArray()) + "\n";
            }
            return text;
        }

        public String draw() {
            String text = "";
            for (int y = 0; y < HEIGHT; y++) {
                text = text + new String(map.select(0, y).toCharArray()) + "\n";
            }
            return text;
        }
    }

    public static void main(String[] args) {
        Dungeon arrays = new WithArrays();
        Dungeon jarray = new WithJArray();
        buildLevel(arrays);
        buildLevel(jarray);

        System.out.print(jarray.draw());
        int[] player = jarray.findPlayer();
        int[] reach = jarray.reachable();
        System.out.println();
        System.out.println("Treasure on the map: " + jarray.countTreasure());
        System.out.println("Player is at: " + player[0] + ", " + player[1]);
        System.out.println("Reachable from the player: " + reach[0] + " floor tiles, " + reach[1] + " treasures");
        System.out.println("What the player sees:");
        System.out.print(jarray.viewAround(player[0], player[1]));
        System.out.println();
        System.out.println("Plain arrays draw the same dungeon: " + arrays.draw().equals(jarray.draw()));
    }
}
