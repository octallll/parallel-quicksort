package quicksort;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Arrays;
import java.util.Random;
import java.util.function.Function;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

public class QuickSortTest {
    private static final int[] PARALLELISMS = {1, 2, 4, 8};
    private static final int LARGE_SIZE = 1000008;

    private final Random random = new Random(572);

    @Test
    @DisplayName("Empty and single element arrays are sorted correct")
    void testEmptyAndSingle() {
        assertSortsCorrect(new int[]{}, "empty");
        assertSortsCorrect(new int[]{7}, "single");
    }

    @Test
    @DisplayName("All small sizes are sorted correct")
    void testSmallSizes() {
        for (int size = 2; size <= 100; size++) {
            for (int i = 0; i < 5; i++) {
                assertSortsCorrect(randomArray(size, size / 2 + 1), "small random");
            }
        }
    }

    @Test
    @DisplayName("Random arrays around sequential threshold and large ones are sorted correct")
    void testRandom() {
        int threshold = ParallelQuickSort.SEQUENTIAL_THRESHOLD;

        for (int size : new int[]{threshold - 1, threshold, threshold + 1, 2000000}) {
            assertSortsCorrect(randomArray(size, 0), "random");
        }
    }

    @Test
    @DisplayName("Structured arrays are sorted correct")
    void testStructured() {
        int n = LARGE_SIZE;

        assertSortsCorrect(generate(n, i -> i), "sorted");
        assertSortsCorrect(generate(n, i -> n - i), "reversed");
        assertSortsCorrect(generate(n, i -> 5), "all equal");
        assertSortsCorrect(generate(n, i -> i < n / 2 ? i : n - i), "organ pipe");
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 10})
    @DisplayName("Arrays with many duplicates are sorted correct")
    void testManyDuplicates(int distinct) {
        assertSortsCorrect(randomArray(LARGE_SIZE, distinct), distinct + " distinct values");
    }

    @Test
    @DisplayName("Copies of one value with a few other values are sorted correct")
    void testFewValuesAmongCopies() {
        int n = LARGE_SIZE;

        assertSortsCorrect(generate(n, i -> i < 100 ? i : 100), "copies of a non-minimal value with smaller ones first");

        assertSortsCorrect(pairsAmongCopies(n, false), "pairs of larger values among copies of the minimum");
        assertSortsCorrect(pairsAmongCopies(n, true), "pairs of smaller values among copies of the maximum");
    }

    @Test
    @DisplayName("Extreme values are sorted correct")
    void testExtremeValues() {
        int[] values = {Integer.MIN_VALUE, Integer.MIN_VALUE + 1, -1, 0, 1, Integer.MAX_VALUE - 1, Integer.MAX_VALUE};

        assertSortsCorrect(generate(LARGE_SIZE, i -> values[random.nextInt(values.length)]), "extreme values");
    }

    @Test
    @DisplayName("Partition splits a range into elements less than, equal to and greater than pivot")
    void testPartition() {
        for (int test = 0; test < 1000; test++) {
            checkPartition(1 + random.nextInt(200));
        }

        for (int blocks = 1; blocks <= 2; blocks++) {
            for (int delta = -1; delta <= 1; delta++) {
                checkPartition(blocks * Partition.BLOCK_SIZE + delta);
            }
        }
    }

    @Test
    @DisplayName("Non positive parallelism is rejected")
    void testInvalidParallelism() {
        assertThrows(IllegalArgumentException.class, () -> ParallelQuickSort.sort(new int[]{2, 1}, 0));
    }

    private void assertSortsCorrect(int[] input, String label) {
        int[] expected = input.clone();
        Arrays.sort(expected);

        int[] seq = input.clone();
        SequentialQuickSort.sort(seq);
        assertArrayEquals(expected, seq, "seq failed on " + label + " (n=" + input.length + ")");

        for (int parallelism : PARALLELISMS) {
            int[] par = input.clone();
            ParallelQuickSort.sort(par, parallelism);
            assertArrayEquals(
                    expected, par, "par(" + parallelism + ") failed on " + label + " (n=" + input.length + ")");
        }
    }

    private void checkPartition(int n) {
        int[] array = randomArray(n, 1 + random.nextInt(n));
        int left = random.nextInt(n / 20 + 1);
        int right = n - 1 - random.nextInt(n / 20 + 1);
        int[] before = array.clone();
        int pivot = array[random.nextInt(left, right + 1)];

        Partition.Counts counts = Partition.sequential(array, new int[n], left, right, pivot);

        for (int i = left; i <= right; i++) {
            String at = "element " + array[i] + " at " + i + " with pivot " + pivot + ", " + counts;
            assertEquals(i - left < counts.less(), array[i] < pivot, at);
            assertEquals(i - left >= counts.less() && i - left < counts.less() + counts.equal(), array[i] == pivot, at);
        }

        int[] expected = Arrays.copyOfRange(before, left, right + 1);
        int[] actual = Arrays.copyOfRange(array, left, right + 1);
        Arrays.sort(expected);
        Arrays.sort(actual);
        assertArrayEquals(expected, actual, "partition lost or duplicated elements");
        assertArrayEquals(Arrays.copyOfRange(before, 0, left), Arrays.copyOfRange(array, 0, left), "changed before the range");
        assertArrayEquals(Arrays.copyOfRange(before, right + 1, n), Arrays.copyOfRange(array, right + 1, n), "changed after the range");
    }

    private int[] randomArray(int size, int bound) {
        return generate(size, i -> bound > 0 ? random.nextInt(bound) : random.nextInt());
    }

    private static int[] generate(int size, Function<Integer, Integer> generator) {
        int[] array = new int[size];

        for (int i = 0; i < size; i++) {
            array[i] = generator.apply(i);
        }

        return array;
    }

    /**
      Генерация корнер кейса для провокации решения на квадратичное время
     **/
    private static int[] pairsAmongCopies(int n, boolean pairsSmaller) {
        int[] array = new int[n];
        Arrays.fill(array, pairsSmaller ? n : 0);
        int levels = (n - SequentialQuickSort.BUBBLE_SORT_THRESHOLD) / 2;

        for (int len = n, level = 0; len >= SequentialQuickSort.BUBBLE_SORT_THRESHOLD; len -= 2, level++) {
            int value = pairsSmaller ? levels - level : level;
            array[len / 4] = value;
            array[len / 2] = value;
        }

        return array;
    }
}
