package ai.deepar.deepar_example;

public class FilterItem {
    private final String name;
    private final int thumbnailResId;

    public FilterItem(String name, int thumbnailResId) {
        this.name = name;
        this.thumbnailResId = thumbnailResId;
    }

    public String getName() {
        return name;
    }

    public int getThumbnailResId() {
        return thumbnailResId;
    }
}