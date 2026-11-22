
import java.nio.file.Path;
import java.util.List;

public class SearchCriteria {

    private String name;
    private String extension;
    private long minSize;
    private long maxSize;
    private List<Path> roots;
    private String locationLabel;

    public SearchCriteria(String name, String extension,
                          long minSize, long maxSize,
                          List<Path> roots, String locationLabel) {

        this.name = name;
        this.extension = extension;
        this.minSize = minSize;
        this.maxSize = maxSize;
        this.roots = roots;
        this.locationLabel = locationLabel;
    }

    public String getName() {
        return name;
    }

    public String getExtension() {
        return extension;
    }

    public long getMinSize() {
        return minSize;
    }

    public long getMaxSize() {
        return maxSize;
    }

    public List<Path> getRoots() {
        return roots;
    }

    public String getLocationLabel() {
        return locationLabel;
    }

    public boolean matches(String fileName, long size) {

        String lowerName = fileName.toLowerCase();

        if (!name.isEmpty()
                && !lowerName.contains(name.toLowerCase())) {
            return false;
        }

        if (!extension.isEmpty()
                && !lowerName.endsWith("." + extension.toLowerCase())) {
            return false;
        }

        return size >= minSize && size <= maxSize;
    }
}
