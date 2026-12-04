package mchorse.mappet.api.utils;

import mchorse.mappet.utils.ICompoundSerializable;

public abstract class AbstractData implements ICompoundSerializable, IID {
    private String id = "";

    @Override
    public String getId() {
        return this.id;
    }

    @Override
    public void setId(String id) {
        this.id = id == null ? "" : id;
    }
}
