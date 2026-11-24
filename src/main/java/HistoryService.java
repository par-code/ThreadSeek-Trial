import model.SearchCriteria;
import java.util.List;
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
