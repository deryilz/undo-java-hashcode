import java.util.*;

class Main {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        System.out.print("Enter seed: ");
        int seed = parseSeed(scanner.nextLine());

        var solutions = findText(seed, 8);
        Collections.sort(solutions);

        System.out.printf("Got solutions: (%s)%n", solutions.size());
        for (String text : solutions) {
            System.out.printf("\"%s\"%n", text);
        }
    }

    // newton's agorithm is black magic bro
    public static int inverse(int a) {
        int x = a;
        x *= 2 - a * x;
        x *= 2 - a * x;
        x *= 2 - a * x;
        x *= 2 - a * x;
        x *= 2 - a * x;
        return x;
    }

    public static int[] inverses31(int maxPow) {
        var inv = inverse(31);

        var arr = new int[maxPow + 1];
        arr[0] = 1;
        for (int i = 1; i < arr.length; i++) {
            arr[i] = arr[i - 1] * inv;
        }

        return arr;
    }

    public static ArrayList<String> findText(int seed, int length) {
        // max size of start/end of output string
        int half = (length + 1) / 2;
        var inverses = inverses31(half);

        // the strings found so far with a certain hashcode
        var map = new HashMap<Integer, List<String>>();

        var queue = new ArrayList<String>();
        queue.add("");

        while (queue.size() != 0) {
            var newQueue = new ArrayList<String>();

            for (String str : queue) {
                map.computeIfAbsent(str.hashCode(), _ -> new ArrayList<>()).add(str);

                if (str.length() < half) {
                    for (char c = 'a'; c <= 'z'; c++) {
                        newQueue.add(str + c);
                    }
                }
            }

            queue = newQueue;
        }

        var solutions = new HashSet<String>();
        for (var entry : map.entrySet()) {
            int hash = entry.getKey();
            for (String end : entry.getValue()) {

                // explanation for this part:
                // hash(str) = 31^n * str[0] + 31^(n-1) * str[1] + ... + 1 * str[n]

                // hash(start + end) = hash(start) * 31^len(end) + hash(end)

                // rearranging, we get:
                // hash(start) = (hash(start + end) - hash(end)) * inv(31 ^ len(end))

                int target = (seed - hash) * inverses[end.length()];
                var starts = map.get(target);

                if (starts != null) {
                    for (String start : starts) {
                        solutions.add(start + end);
                    }
                }
            }
        }

        return new ArrayList<String>(solutions);
    }

    public static int parseSeed(String text) {
        try {
            return Integer.parseInt(text);
        } catch (Exception e) {
            return text.hashCode();
        }
    }
}
