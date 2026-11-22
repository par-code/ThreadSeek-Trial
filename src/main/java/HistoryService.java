
import java.util.List;

public interface HistoryService {

    void save(
            SearchCriteria criteria,
            int totalFound,
            double seconds
    );

    List<String> getRecent(int limit);

    void clear();
}
