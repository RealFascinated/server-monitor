package collector

import "fascinated.cc/monitor/agent/internal/ingest"

// Result is the assembled metric snapshot returned by Sampler.Snapshot.
//
// Field ownership:
//   - Fast (tick): ServerMetrics (rate fields), InterfaceMetrics, DiskMetrics IO rates, ZfsArcMetrics, PsiMetrics,
//     MdArrayMetrics
//   - Slow (refreshSlow): ZfsPoolMetrics, DockerContainers, GPUMetrics, TCPConnectionMetrics,
//     SmartMetrics, TemperatureMetrics, PageCacheHitPercent, DiskMetrics capacity fields
//     (used/total/inodes)
type Result struct {
	ServerMetrics        ingest.ServerMetrics
	InterfaceMetrics     []ingest.InterfaceMetrics
	DiskMetrics          []ingest.DiskMetric
	ZfsArcMetrics        *ingest.ZFSArcMetrics
	PsiMetrics           *ingest.PsiMetrics
	MdArrayMetrics       []ingest.MdArrayMetric
	ZfsPoolMetrics       []ingest.ZfsPoolMetric
	DockerContainers     []ingest.DockerContainerMetric
	GPUMetrics           []ingest.GPUMetric
	TCPConnectionMetrics []ingest.TCPConnectionMetric
	SmartMetrics         []ingest.SmartMetric
}
