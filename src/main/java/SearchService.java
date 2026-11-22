
import java.util.List;

public interface SearchService {

    List<FileResult> search(
            SearchCriteria criteria,
            SearchStats stats
    );
}
