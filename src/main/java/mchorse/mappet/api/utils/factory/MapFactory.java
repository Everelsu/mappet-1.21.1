package mchorse.mappet.api.utils.factory;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

public class MapFactory<T> implements IFactory<T> {
    private final Map<String, Entry<T>> entries = new LinkedHashMap<>();

    public <S extends T> MapFactory<T> register(String type, Class<S> clazz, Supplier<S> supplier, int color) {
        this.entries.put(type, new Entry<>(type, clazz, supplier, color));
        return this;
    }

    @Override
    public T create(String type) {
        Entry<T> entry = this.entries.get(type);
        return entry != null ? entry.supplier.get() : null;
    }

    @Override
    public String getType(T object) {
        return object == null ? "" : this.getType((Class<? extends T>) object.getClass());
    }

    @Override
    public String getType(Class<? extends T> clazz) {
        for (Entry<T> entry : this.entries.values()) {
            if (entry.clazz == clazz) {
                return entry.type;
            }
        }
        return "";
    }

    @Override
    public int getColor(T object) {
        return this.getColor(this.getType(object));
    }

    @Override
    public int getColor(String type) {
        Entry<T> entry = this.entries.get(type);
        return entry != null ? entry.color : 0xffffff;
    }

    @Override
    public Collection<String> getKeys() {
        return this.entries.keySet();
    }

    private record Entry<T>(String type, Class<? extends T> clazz, Supplier<? extends T> supplier, int color) {}
}
