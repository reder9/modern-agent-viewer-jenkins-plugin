# AGENTS.md — Agent Lens Jenkins Plugin (`agent-lens`)

## Overview
- **Plugin ID**: `agent-lens`
- **Repository**: `jenkinsci/agent-lens-plugin`
- **Java Package**: `io.jenkins.plugins.agentlens`
- **Jenkins Baseline**: `2.555.x` (`org.jenkins-ci.plugins:plugin:6.2250.va_d01d559a_209`, Java 17 / 21+)

Provides a real-time agent observability, telemetry, queue inspection, cloud provisioner detection, and node management dashboard for Jenkins controllers and agents.

---

## Build, Test & Verification Commands

### Prerequisites
- **JDK**: Java 21 (recommended) or Java 17+
- **Maven**: Apache Maven `3.9+`

### Core Maven Commands
```bash
# Full build, unit/integration tests, SpotBugs, and Enforcer checks (always run before opening a PR)
mvn clean verify

# Run unit tests quickly (skipping slow InjectedTest Jelly scan during development)
mvn test -Dtest=!InjectedTest

# Run a specific test class
mvn test -Dtest=AgentLensActionTest
mvn test -Dtest=AgentProvisionerDetectorTest

# Run SpotBugs and Maven Enforcer checks directly
mvn spotbugs:check

# Package the .hpi plugin artifact without running tests
mvn clean package -DskipTests

# Start a local Jenkins instance at http://localhost:8080/jenkins
mvn hpi:run
```

---

## Architecture & Source Layout

- `src/main/java/io/jenkins/plugins/agentlens/`
  - `AgentLensAction.java`, `AgentLensComputerAction.java`, `AgentLensComputerSetAction.java`, `AgentLensPageDecorator.java` — Stapler actions and UI entry points for the global `/agents` dashboard and individual node views.
  - `AgentLensDataService.java` & `api/AgentLensJsonSerializer.java` — Aggregates agent telemetry, executor utilization, JVM version/clock-drift diagnostics, and queue metrics into JSON DTOs.
  - `configuration/AgentLensGlobalConfiguration.java` — Global configuration (`@Symbol("agentLens")`, redirect/modernize toggles, refresh intervals, storage thresholds).
  - `api/dto/` — DTOs (`AgentOverviewDto`, `AgentDto`, `ConnectionDto`, `ExecutorSlotDto`, `JvmDto`, `OsDto`, `ProvisionerDto`, `QueueItemDto`, `QueueOverviewDto`, `StorageDto`, `TimeMetricsDto`).
  - `detector/` — Cloud and node provisioner detectors (`AwsEc2Detector`, `AzureDetector`, `DockerDetector`, `GcpDetector`, `KubernetesDetector`, `NomadDetector`, `OpenStackDetector`, `ProxmoxDetector`, `SwarmDetector`, `VSphereDetector`, `GenericCloudDetector`, `BuiltInNodeDetector`).
  - `monitoring/` & `monitoring/callable/` — Non-blocking background telemetry executor (`AgentLensTelemetryExecutor`, `AgentLensTelemetryRefresher`, `AgentLensComputerListener`) and `MasterToSlaveCallable` probes (`FetchOsInfoCallable`, `FetchStorageCallable`, `FetchHostUptimeCallable`, `FetchAgentNetworkCallable`, `ExecuteDiagnosticCommandCallable`).
  - `queue/QueueInspectionService.java` — Memoized build queue inspection and blockage reason analysis.
- `src/main/resources/io/jenkins/plugins/agentlens/` & `src/main/webapp/`
  - Jelly views, CSS custom property stylesheets (`agent-lens.css`), and CSP-compliant frontend scripts (`agent-lens.js`, `agent-lens-node.js`, `agent-lens-banner.js`).
- `src/test/java/io/jenkins/plugins/agentlens/`
  - `AgentLensActionTest.java`, `AgentLensGlobalConfigurationTest.java`, `AgentProvisionerDetectorTest.java`, `AgentOsDetectorTest.java`, `AgentStorageAndUptimeTest.java`, `QueueInspectionServiceTest.java`, `monitoring/*Test.java`.

---

## Coding, Security & UI Guardrails

1. **Endpoint Security & Permissions**:
   - Annotate all state-mutating Stapler endpoints (`doLaunchAgent`, `doToggleOffline`, `doExecuteDiagnostic`, `doCheck*`, etc.) with `@RequirePOST` / `@POST`.
   - Always enforce appropriate Jenkins permissions (`Computer.CONNECT`, `Computer.DISCONNECT`, `Jenkins.ADMINISTER`, `Computer.CONFIGURE`) before returning sensitive telemetry or mutating node state.
2. **Non-Blocking Telemetry over Remoting**:
   - Never perform synchronous Remoting calls (`VirtualChannel.call(...)`) on HTTP request threads. All remote agent probes must execute asynchronously via `AgentLensTelemetryExecutor` with bounded timeouts and cached results.
3. **Jenkins CSP & Theme Compliance**:
   - Strictly use theme-aware CSS custom properties mapped to Jenkins theme variables across all declarations.
   - Never use raw emojis in UI templates, badges, or Java strings; use dedicated SVG icons.
   - Never call native browser `alert()`, `confirm()`, or `prompt()`; use custom modal dialogs and toast notifications.
