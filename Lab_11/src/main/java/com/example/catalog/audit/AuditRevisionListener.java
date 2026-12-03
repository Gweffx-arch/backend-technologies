package com.example.catalog.audit;

import com.example.catalog.security.CurrentAuditor;
import org.hibernate.envers.RevisionListener;

public class AuditRevisionListener implements RevisionListener {
    @Override
    public void newRevision(Object revisionEntity) {
        ((AuditRevision) revisionEntity).setChangedBy(CurrentAuditor.require());
    }
}