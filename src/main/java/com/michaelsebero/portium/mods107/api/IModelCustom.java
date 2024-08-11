package com.michaelsebero.portium.mods107.api;

/** Forge 1.7.10's {@code IModelCustom}: a model file (OBJ) drawn by part. */
public interface IModelCustom {

    String getType();

    void renderAll();

    void renderOnly(String... groups);

    void renderPart(String name);

    void renderAllExcept(String... groups);
}
