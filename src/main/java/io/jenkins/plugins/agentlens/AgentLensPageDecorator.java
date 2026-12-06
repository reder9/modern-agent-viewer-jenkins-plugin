package io.jenkins.plugins.agentlens;

import hudson.Extension;
import hudson.model.Computer;
import hudson.model.ComputerSet;
import hudson.model.PageDecorator;
import io.jenkins.plugins.agentlens.configuration.AgentLensGlobalConfiguration;
import java.util.List;
import org.kohsuke.stapler.Ancestor;
import org.kohsuke.stapler.Stapler;
import org.kohsuke.stapler.StaplerRequest2;

/**
 * Decorates the classic /computer/ overview and individual /computer/{name}/ pages
 * using Stapler ancestor resolution so jobs named "computer", createItem, and agents
 * named "new" are handled accurately.
 */
@Extension
public class AgentLensPageDecorator extends PageDecorator {

    private Object getLastAncestorObject(StaplerRequest2 req) {
        if (req == null) {
            return null;
        }
        List<Ancestor> ancestors = req.getAncestors();
        if (ancestors == null || ancestors.isEmpty()) {
            return null;
        }
        return ancestors.get(ancestors.size() - 1).getObject();
    }

    public boolean isComputerPage() {
        StaplerRequest2 req = Stapler.getCurrentRequest2();
        if (req == null) {
            return false;
        }
        Object last = getLastAncestorObject(req);
        if (!(last instanceof ComputerSet)) {
            return false;
        }
        String rest = req.getRestOfPath();
        return rest == null || rest.isEmpty() || "/".equals(rest);
    }

    public boolean isIndividualComputerPage() {
        StaplerRequest2 req = Stapler.getCurrentRequest2();
        if (req == null) {
            return false;
        }
        Object last = getLastAncestorObject(req);
        if (!(last instanceof Computer)) {
            return false;
        }
        String rest = req.getRestOfPath();
        return rest == null || rest.isEmpty() || "/".equals(rest);
    }

    public String getCurrentComputerName() {
        StaplerRequest2 req = Stapler.getCurrentRequest2();
        Object last = getLastAncestorObject(req);
        if (last instanceof Computer) {
            String name = ((Computer) last).getName();
            return name.isEmpty() ? "(built-in)" : name;
        }
        return null;
    }

    public boolean isModernizeComputerPages() {
        return AgentLensGlobalConfiguration.get().isModernizeComputerPages();
    }

    public boolean isExplicitModernView() {
        StaplerRequest2 req = Stapler.getCurrentRequest2();
        return req != null && "modern".equalsIgnoreCase(req.getParameter("view"));
    }

    public boolean shouldModernizeCurrentNodePage() {
        return isModernizeComputerPages() || isExplicitModernView();
    }

    public boolean shouldRedirect() {
        if (!isComputerPage()) {
            return false;
        }
        StaplerRequest2 req = Stapler.getCurrentRequest2();
        if (req != null && "true".equalsIgnoreCase(req.getParameter("legacy"))) {
            return false;
        }
        return AgentLensGlobalConfiguration.get().isRedirectComputerSet();
    }
}
