package service;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Stream;

import model.FileResult;
import model.SearchCriteria;
import model.SearchStats;

/** Searches files using a fixed-size worker pool. */
public class ConcurrentSearchService implements SearchService {
    private final int threadCount;

    public ConcurrentSearchService() {
        this(Runtime.getRuntime().availableProcessors());
    }

    public ConcurrentSearchService(int threadCount) {
        this.threadCount = Math.max(1, threadCount);
    }

    @Override
    public List<FileResult> search(SearchCriteria criteria, SearchStats stats) {
        List<FileResult> results = Collections.synchronizedList(new ArrayList<>());
        AtomicLong scanned = new AtomicLong();
        AtomicLong matched = new AtomicLong();
        AtomicLong errors = new AtomicLong();
        long start = System.currentTimeMillis();

        if (criteria == null) {
            if (stats != null) fillStats(stats, scanned, matched, errors, start);
            return results;
        }

        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        List<Future<?>> pending = new ArrayList<>();
        final int batchLimit = Math.max(64, threadCount * 32);

        try {
            for (File root : criteria.getRoots()) {
                if (root == null || !root.exists() || !root.canRead()) {
                    errors.incrementAndGet();
                    continue;
                }

                Path rootPath = root.toPath();
                if (Files.isRegularFile(rootPath)) {
                    submitFile(rootPath, criteria, executor, pending, results, scanned, matched, errors);
                } else if (Files.isDirectory(rootPath)) {
                    try (Stream<Path> paths = Files.walk(rootPath)) {
                        java.util.Iterator<Path> iterator = paths.filter(Files::isRegularFile).iterator();
                        while (iterator.hasNext()) {
                            Path path = iterator.next();
                            submitFile(path, criteria, executor, pending, results, scanned, matched, errors);
                            if (pending.size() >= batchLimit) waitForBatch(pending, errors);
                        }
                    } catch (IOException | SecurityException ex) {
                        errors.incrementAndGet();
                    }
                } else {
                    errors.incrementAndGet();
                }
            }
            waitForBatch(pending, errors);
        } finally {
            executor.shutdown();
        }

        if (stats != null) fillStats(stats, scanned, matched, errors, start);
        synchronized (results) {
            return new ArrayList<>(results);
        }
    }

    private void submitFile(Path path, SearchCriteria criteria, ExecutorService executor,
                            List<Future<?>> pending, List<FileResult> results,
                            AtomicLong scanned, AtomicLong matched, AtomicLong errors) {
        pending.add(executor.submit(() -> {
            scanned.incrementAndGet();
            try {
                File file = path.toFile();
                if (matches(file, criteria)) {
                    results.add(new FileResult(file.getName(), file.getAbsolutePath(),
                            Files.size(path), Files.getLastModifiedTime(path).toMillis()));
                    matched.incrementAndGet();
                }
            } catch (IOException | SecurityException ex) {
                errors.incrementAndGet();
            }
        }));
    }

    private void waitForBatch(List<Future<?>> pending, AtomicLong errors) {
        for (Future<?> future : pending) {
            try {
                future.get();
            } catch (Exception ex) {
                errors.incrementAndGet();
            }
        }
        pending.clear();
    }

    private boolean matches(File file, SearchCriteria criteria) {
        String name = file.getName();
        String keyword = criteria.getKeyword();
        String extension = criteria.getExtension();
        if (!criteria.isCaseSensitive()) {
            name = name.toLowerCase(Locale.ROOT);
            keyword = keyword.toLowerCase(Locale.ROOT);
            extension = extension.toLowerCase(Locale.ROOT);
        }
        if (!keyword.isEmpty() && !name.contains(keyword)) return false;
        if (!extension.isEmpty()) {
            if (extension.startsWith(".")) extension = extension.substring(1);
            int dot = name.lastIndexOf('.');
            if (dot < 0 || !name.substring(dot + 1).equals(extension)) return false;
        }
        long size = file.length();
        return size >= criteria.getMinSize() && size <= criteria.getMaxSize();
    }

    private void fillStats(SearchStats stats, AtomicLong scanned, AtomicLong matched,
                           AtomicLong errors, long start) {
        stats.setFilesScanned(scanned.get());
        stats.setFilesMatched(matched.get());
        stats.setErrors(errors.get());
        stats.setTimeTaken(System.currentTimeMillis() - start);
    }

    public int getThreadCount() { return threadCount; }
}
