package cachehit

import (
	"bufio"
	"io"
	"strconv"
	"strings"
)

// minSampleBytes is the smallest amount of requested read traffic that can
// produce a meaningful hit rate. Below it one small uncached read swings the
// percentage across the whole range.
const minSampleBytes = 1 << 20

// Counters are the two /proc/<pid>/io fields that separate bytes served from
// the page cache from bytes fetched from storage. Both are cumulative for the
// life of the process.
type Counters struct {
	// Rchar is the bytes requested by read syscalls, including cache hits.
	Rchar int64
	// ReadBytes is the bytes actually fetched from block devices.
	ReadBytes int64
}

// Parse extracts the counters from a /proc/<pid>/io body. It reports false when
// either counter is missing, which happens on kernels without io accounting.
func Parse(r io.Reader) (Counters, bool) {
	var counters Counters
	var hasRchar, hasReadBytes bool

	scanner := bufio.NewScanner(r)
	for scanner.Scan() {
		key, value, found := strings.Cut(scanner.Text(), ":")
		if !found {
			continue
		}
		parsed, err := strconv.ParseInt(strings.TrimSpace(value), 10, 64)
		if err != nil {
			continue
		}
		switch strings.TrimSpace(key) {
		case "rchar":
			counters.Rchar = parsed
			hasRchar = true
		case "read_bytes":
			counters.ReadBytes = parsed
			hasReadBytes = true
		}
	}
	return counters, hasRchar && hasReadBytes
}

// Compute returns the page cache hit rate between two samples of per-pid
// counters, or nil when the requested traffic between them is too small to be
// meaningful. Only pids present in both samples count, so processes that exited
// between samples drop out, and a pid whose counters went backwards (a restart
// reused the pid) is skipped rather than producing a negative delta.
func Compute(previous, current map[int]Counters) *float64 {
	var requested, fetched int64
	for pid, before := range previous {
		after, found := current[pid]
		if !found {
			continue
		}
		deltaRequested := after.Rchar - before.Rchar
		deltaFetched := after.ReadBytes - before.ReadBytes
		if deltaRequested < 0 || deltaFetched < 0 {
			continue
		}
		requested += deltaRequested
		fetched += deltaFetched
	}
	if requested < minSampleBytes {
		return nil
	}

	hitPercent := (1 - float64(fetched)/float64(requested)) * 100
	// read_bytes can exceed rchar when readahead fetches more than was asked
	// for; report that as a total miss rather than a negative rate.
	hitPercent = max(0, min(100, hitPercent))
	return &hitPercent
}
