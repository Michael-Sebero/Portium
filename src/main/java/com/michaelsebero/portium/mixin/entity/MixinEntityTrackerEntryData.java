package com.michaelsebero.portium.mixin.entity;

import com.michaelsebero.portium.diagnostics.ProblemReport;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityTrackerEntry;
import net.minecraft.network.datasync.EntityDataManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * An entity whose synced data holds a value of another type than its parameter's serializer (a mod's entity, or two
 * mods' code writing one slot) took the whole server down when its update was sent. Such a slot is reported, by entity,
 * slot, serializer and value, and left out of the update; the entity and the server go on.
 */
@Mixin(EntityTrackerEntry.class)
public abstract class MixinEntityTrackerEntryData {

    @Shadow @Final private Entity trackedEntity;

    @Inject(method = "sendMetadata", at = @At("HEAD"))
    private void portium$checkData(CallbackInfo ci) {
        EntityDataManager data = this.trackedEntity.getDataManager();
        if (!data.isDirty()) return;
        List<EntityDataManager.DataEntry<?>> entries = data.getAll();
        if (entries == null) return;
        for (EntityDataManager.DataEntry<?> entry : entries) {
            if (!entry.isDirty()) continue;
            try {
                copy(entry);
            } catch (ClassCastException e) {
                entry.setDirty(false);
                Object value = entry.getValue();
                ProblemReport.record("synced data slot " + entry.getKey().getId() + " of " + this.trackedEntity.getClass().getName() + " (serializer "
                        + net.minecraft.network.datasync.DataSerializers.getSerializerId(entry.getKey().getSerializer()) + ", value "
                        + (value == null ? "null" : value.getClass().getName() + " " + value) + ") wasn't sent", e);
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static <T> void copy(EntityDataManager.DataEntry<T> entry) {
        entry.getKey().getSerializer().copyValue(entry.getValue());
    }
}
