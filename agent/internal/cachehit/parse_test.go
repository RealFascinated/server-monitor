package cachehit

import (
	"strings"
	"testing"
)

func TestParse(t *testing.T) {
	t.Parallel()

	tests := []struct {
		name  string
		input string
		want  Counters
		ok    bool
	}{
		{
			name: "full io file",
			input: `rchar: 123456789
wchar: 987654321
syscr: 1000
syscw: 2000
read_bytes: 12345678
write_bytes: 90000000
cancelled_write_bytes: 0
`,
			want: Counters{Rchar: 123456789, ReadBytes: 12345678},
			ok:   true,
		},
		{
			name:  "missing read bytes",
			input: "rchar: 10\nwchar: 20\n",
			ok:    false,
		},
		{
			name:  "unparsable values",
			input: "rchar: nope\nread_bytes: 5\n",
			ok:    false,
		},
		{
			name:  "empty",
			input: "",
			ok:    false,
		},
	}

	for _, tt := range tests {
		tt := tt
		t.Run(tt.name, func(t *testing.T) {
			t.Parallel()

			got, ok := Parse(strings.NewReader(tt.input))
			if ok != tt.ok {
				t.Fatalf("ok = %v, want %v", ok, tt.ok)
			}
			if ok && got != tt.want {
				t.Fatalf("counters = %+v, want %+v", got, tt.want)
			}
		})
	}
}

func TestCompute(t *testing.T) {
	t.Parallel()

	const mib = 1 << 20

	tests := []struct {
		name     string
		previous map[int]Counters
		current  map[int]Counters
		want     *float64
	}{
		{
			name: "normal",
			previous: map[int]Counters{
				1: {Rchar: 2 * mib, ReadBytes: mib},
				2: {Rchar: mib, ReadBytes: 0},
			},
			current: map[int]Counters{
				1: {Rchar: 6 * mib, ReadBytes: 3 * mib},
				2: {Rchar: 5 * mib, ReadBytes: 2 * mib},
			},
			// 8 MiB requested, 4 MiB fetched from storage.
			want: ptrFloat(50),
		},
		{
			name: "pid exited",
			previous: map[int]Counters{
				1: {Rchar: mib, ReadBytes: 0},
				2: {Rchar: mib, ReadBytes: 0},
			},
			current: map[int]Counters{
				1: {Rchar: 3 * mib, ReadBytes: mib},
			},
			// The exited pid contributes nothing, even though its last counters
			// would otherwise look like traffic.
			want: ptrFloat(50),
		},
		{
			name: "counter reset",
			previous: map[int]Counters{
				1: {Rchar: 3 * mib, ReadBytes: 2 * mib},
				2: {Rchar: mib, ReadBytes: 0},
			},
			current: map[int]Counters{
				1: {Rchar: 10, ReadBytes: 5},
				2: {Rchar: 3 * mib, ReadBytes: mib},
			},
			// The restarted pid is skipped; the surviving pid requested 2 MiB
			// and fetched 1 MiB.
			want: ptrFloat(50),
		},
		{
			name: "tiny traffic",
			previous: map[int]Counters{
				1: {Rchar: 100, ReadBytes: 0},
			},
			current: map[int]Counters{
				1: {Rchar: 1000, ReadBytes: 500},
			},
			want: nil,
		},
		{
			name:     "first sample",
			previous: map[int]Counters{},
			current: map[int]Counters{
				1: {Rchar: 10 * mib, ReadBytes: mib},
			},
			want: nil,
		},
		{
			name: "readahead clamps to zero",
			previous: map[int]Counters{
				1: {Rchar: mib, ReadBytes: 0},
			},
			current: map[int]Counters{
				1: {Rchar: 2 * mib, ReadBytes: 4 * mib},
			},
			want: ptrFloat(0),
		},
		{
			name: "fully cached clamps to hundred",
			previous: map[int]Counters{
				1: {Rchar: mib, ReadBytes: mib},
			},
			current: map[int]Counters{
				1: {Rchar: 3 * mib, ReadBytes: mib},
			},
			want: ptrFloat(100),
		},
	}

	for _, tt := range tests {
		tt := tt
		t.Run(tt.name, func(t *testing.T) {
			t.Parallel()

			got := Compute(tt.previous, tt.current)
			if got == nil || tt.want == nil {
				if got != nil || tt.want != nil {
					t.Fatalf("hit percent = %v, want %v", got, tt.want)
				}
				return
			}
			if *got != *tt.want {
				t.Fatalf("hit percent = %v, want %v", *got, *tt.want)
			}
		})
	}
}

func ptrFloat(v float64) *float64 { return &v }
