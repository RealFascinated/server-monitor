//go:build linux

package cachehit

import (
	"os"
	"path/filepath"
	"strconv"

	"fascinated.cc/monitor/agent/internal/linux"
)

// Read samples /proc/<pid>/io for every process and returns the page cache hit
// rate since the previous sample together with the sample to pass back next
// time. The returned sample replaces the previous one, so exited processes stop
// contributing. It returns nil when no process appears in both samples or when
// the traffic between them is too small to measure.
func Read(previous map[int]Counters) (*float64, map[int]Counters) {
	current := readCounters()
	return Compute(previous, current), current
}

// readCounters reads the counters of every numeric /proc entry. Processes that
// exit mid-scan, or that the agent may not inspect, are skipped silently.
func readCounters() map[int]Counters {
	procRoot := linux.HostPath("/proc")
	entries, err := os.ReadDir(procRoot)
	if err != nil {
		return nil
	}

	counters := make(map[int]Counters, len(entries))
	for _, entry := range entries {
		pid, err := strconv.Atoi(entry.Name())
		if err != nil || pid <= 0 {
			continue
		}
		file, err := os.Open(filepath.Join(procRoot, entry.Name(), "io"))
		if err != nil {
			continue
		}
		parsed, ok := Parse(file)
		file.Close()
		if !ok {
			continue
		}
		counters[pid] = parsed
	}
	return counters
}
