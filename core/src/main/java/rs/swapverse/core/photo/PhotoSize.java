package rs.swapverse.core.photo;

enum PhotoSize {
    LARGE(1600), SMALL(480);

    /** The longer side in pixels; a smaller photo stays as it is. */
    final int longerSide;

    PhotoSize(int longerSide) {
        this.longerSide = longerSide;
    }
}
