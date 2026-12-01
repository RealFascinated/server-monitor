package cc.fascinated.monitor.common.web;

import cc.fascinated.monitor.common.exception.impl.BadRequestException;
import lombok.AllArgsConstructor;
import lombok.Getter;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.function.Function;

/**
 * One page of a larger result set. The page size and total are fixed at construction, so a page cannot be read with
 * a half-configured instance.
 */
public class Pagination<T> {
    /** Largest page any list endpoint or tool serves. */
    public static final int MAX_PAGE_SIZE = 50;
    /** Page size used when a client does not choose one. */
    public static final int DEFAULT_PAGE_SIZE = 20;

    private final int itemsPerPage;
    private final long totalItems;

    public Pagination(int itemsPerPage, long totalItems) {
        if (itemsPerPage < 1) {
            throw new IllegalArgumentException("itemsPerPage must be at least 1");
        }
        if (totalItems < 0) {
            throw new IllegalArgumentException("totalItems must not be negative");
        }
        this.itemsPerPage = itemsPerPage;
        this.totalItems = totalItems;
    }

    /**
     * Rejects a client-chosen page size outside {@code 1..MAX_PAGE_SIZE}.
     *
     * @throws BadRequestException when the size is out of range
     */
    public static int requirePageSize(int count) {
        if (count < 1 || count > MAX_PAGE_SIZE) {
            throw new BadRequestException("count must be between 1 and %d".formatted(MAX_PAGE_SIZE));
        }
        return count;
    }

    /**
     * @param page    one-based page number
     * @param fetcher reads the rows at the offset it is given
     * @throws BadRequestException when the page does not exist
     */
    public Page<T> getPage(int page, Function<PageCallback, List<T>> fetcher) {
        if (this.totalItems == 0 && page == 1) {
            return empty();
        }
        long skip = (long) (page - 1) * this.itemsPerPage;
        if (page < 1 || skip >= this.totalItems || skip > Integer.MAX_VALUE) {
            throw new BadRequestException("Invalid or unknown page '%s'".formatted(page));
        }
        return new Page<>(
                fetcher.apply(new PageCallback(this.itemsPerPage, (int) skip)),
                this.totalItems,
                this.itemsPerPage,
                (int) Math.ceilDiv(this.totalItems, this.itemsPerPage)
        );
    }

    private Page<T> empty() {
        return new Page<>(List.of(), this.totalItems, this.itemsPerPage, 0);
    }

    /** One page of results plus the counts the UI needs for a pager. */
    @Getter
    @AllArgsConstructor
    public static class Page<T> {
        private List<T> items;
        private long totalItems;
        private int itemsPerPage;
        private int totalPages;
    }

    /** Page window handed to the query callback: how many items to skip and take. */
    public record PageCallback(int limit, int skip) {
        /** The unsorted Spring Data page covering this window. */
        public PageRequest toPageRequest() {
            return PageRequest.of(this.skip / this.limit, this.limit);
        }

        /** The Spring Data page covering this window, ordered by {@code sort}. */
        public PageRequest toPageRequest(Sort sort) {
            return PageRequest.of(this.skip / this.limit, this.limit, sort);
        }
    }
}
