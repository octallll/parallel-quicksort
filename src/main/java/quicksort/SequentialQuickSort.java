package quicksort;

import java.util.concurrent.ThreadLocalRandom;

public class SequentialQuickSort {
    static final int BUBBLE_SORT_THRESHOLD = 24;

    public static void sort(int[] array) {
        if (array.length > 1) {
            sort(array, new int[array.length], 0, array.length - 1);
        }
    }

    static void sort(int[] array, int[] buffer, int left, int right) {
        if (right - left < BUBBLE_SORT_THRESHOLD) {
            bubbleSort(array, left, right);
            return;
        }

        int pivot = pivot(array, left, right);

        Partition.Counts counts = Partition.sequential(array, buffer, left, right, pivot);

        sort(array, buffer, left, left + counts.less() - 1);
        sort(array, buffer, left + counts.less() + counts.equal(), right);
    }

    static int pivot(int[] array, int left, int right) {
        ThreadLocalRandom random = ThreadLocalRandom.current();

        int length = right - left + 1;

        int a = array[left + random.nextInt(length)];
        int b = array[left + random.nextInt(length)];
        int c = array[left + random.nextInt(length)];

        return median(a, b, c);
    }

    private static int median(int a, int b, int c) {
        if (a < b) {
            return b < c ? b : (a < c ? c : a);
        }

        return a < c ? a : (b < c ? c : b);
    }

    private static void bubbleSort(int[] array, int left, int right) {
        for (int end = right; end > left; end--) {
            boolean swapped = false;

            for (int i = left; i < end; i++) {
                if (array[i] > array[i + 1]) {
                    swap(array, i, i + 1);
                    swapped = true;
                }
            }

            if (!swapped) {
                return;
            }
        }
    }

    private static void swap(int[] array, int i, int j) {
        int tmp = array[i];
        array[i] = array[j];
        array[j] = tmp;
    }
}
