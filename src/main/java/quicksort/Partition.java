package quicksort;

class Partition {
    static final int BLOCK_SIZE = 50000;

    record Counts(int less, int equal) {}

    static Counts sequential(int[] array, int[] buffer, int left, int right, int pivot) {
        int blocks = blocks(left, right);
        int[] lessOffsets = new int[blocks + 1];
        int[] equalOffsets = new int[blocks + 1];

        for (int block = 0; block < blocks; block++) {
            splitBlock(array, buffer, left, right, block, pivot, lessOffsets, equalOffsets);
        }

        scan(lessOffsets);
        scan(equalOffsets);

        for (int block = 0; block < blocks; block++) {
            copyBlock(array, buffer, left, right, block, pivot, lessOffsets, equalOffsets);
        }

        return new Counts(lessOffsets[blocks], equalOffsets[blocks]);
    }

    static int blocks(int left, int right) {
        return (right - left) / BLOCK_SIZE + 1;
    }

    /**
     Копирует элементы блока под номером {@param block} в итоговый массив после уже скопированных блоков.
     **/
    static void splitBlock(int[] array, int[] buffer, int left, int right, int block, int pivot, int[] lessOffsets, int[] equalOffsets) {
        int start = blockStart(left, block);
        int end = blockEnd(left, right, block);
        int lessIndex = start;
        int greaterIndex = end;
        int equal = 0;

        for (int i = start; i <= end; i++) {
            int value = array[i];
            int isLess = value < pivot ? 1 : 0;
            int isGreater = value > pivot ? 1 : 0;

            // Написано не через if, чтобы процессор не пытался угадать результат ветвления
            // Неверно записанный элемент будет перетерт следующим верным
            buffer[lessIndex] = value;
            buffer[greaterIndex] = value;
            lessIndex += isLess;
            greaterIndex -= isGreater;
            equal += 1 - isLess - isGreater;
        }

        lessOffsets[block + 1] = lessIndex - start;
        equalOffsets[block + 1] = equal;
    }

    static void scan(int[] offsets) {
        for (int block = 1; block < offsets.length; block++) {
            offsets[block] += offsets[block - 1];
        }
    }

    /**
      Копирует элементы блока {@param block} на итоговые места
     **/
    static void copyBlock(int[] array, int[] buffer, int left, int right, int block, int pivot, int[] lessOffsets, int[] equalOffsets) {
        int start = blockStart(left, block);
        int end = blockEnd(left, right, block);
        int totalLess = lessOffsets[lessOffsets.length - 1];
        int totalEqual = equalOffsets[equalOffsets.length - 1];
        int less = lessOffsets[block + 1] - lessOffsets[block];
        int equal = equalOffsets[block + 1] - equalOffsets[block];
        int greater = end - start + 1 - less - equal;
        int lessTo = left + lessOffsets[block];
        int equalTo = left + totalLess + equalOffsets[block];
        int greaterTo = left + totalLess + totalEqual + (start - left) - lessOffsets[block] - equalOffsets[block];

        for (int i = 0; i < less; i++) {
            array[lessTo + i] = buffer[start + i];
        }

        for (int i = 0; i < equal; i++) {
            array[equalTo + i] = pivot;
        }

        for (int i = 0; i < greater; i++) {
            array[greaterTo + i] = buffer[end - i];
        }
    }

    private static int blockStart(int left, int block) {
        return left + block * BLOCK_SIZE;
    }

    private static int blockEnd(int left, int right, int block) {
        int end = left + block * BLOCK_SIZE + BLOCK_SIZE - 1;

        return end < right ? end : right;
    }
}
