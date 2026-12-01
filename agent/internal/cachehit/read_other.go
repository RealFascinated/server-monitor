//go:build !linux

package cachehit

// Read returns no page cache hit rate on platforms without /proc/<pid>/io.
func Read(previous map[int]Counters) (*float64, map[int]Counters) {
	return nil, nil
}
