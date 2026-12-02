package com.example.lab11;

import org.hibernate.envers.RevisionListener;

public class Lab11RevisionListener implements RevisionListener {
    @Override
    public void newRevision(Object revisionEntity) {
        ((Lab11RevisionEntity) revisionEntity).setActor(Lab11AuditIdentity.current());
    }
}
