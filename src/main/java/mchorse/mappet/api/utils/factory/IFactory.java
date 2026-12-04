package mchorse.mappet.api.utils.factory;

import java.util.Collection;

public interface IFactory<T> {
    T create(String type);

    String getType(T object);

    String getType(Class<? extends T> clazz);

    int getColor(T object);

    int getColor(String type);

    Collection<String> getKeys();
}
