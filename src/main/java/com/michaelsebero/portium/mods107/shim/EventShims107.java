package com.michaelsebero.portium.mods107.shim;

import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.EventBus;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.IEventListener;
import net.minecraftforge.fml.common.eventhandler.ListenerList;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.apache.logging.log4j.LogManager;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/**
 * Forge 1.7.10's {@code EventBus.register(object)}. 1.12's makes each handler a class of its own, defined in a loader that can only
 * see the game's classes, so a 1.7.10 mod's handler (loaded by Portium's own loader) isn't found; the handler is put straight into the
 * event's listener list, as the bus does, calling the method by reflection.
 */
public final class EventShims107 {

    private static Field busId;

    /** {@code channel.register(handler)}: on the channel's own bus, as {@link #register} does for the game's. */
    public static void registerChannel(net.minecraftforge.fml.common.network.FMLEventChannel channel, Object handler) {
        EventBus bus = channelBus(channel);
        if (bus != null) register(bus, handler);
    }

    /** {@code channel.unregister(handler)}: 1.7.10 mods register their channel handlers once and keep them. */
    public static void unregisterChannel(net.minecraftforge.fml.common.network.FMLEventChannel channel, Object handler) {}

    private static EventBus channelBus(net.minecraftforge.fml.common.network.FMLEventChannel channel) {
        try {
            java.lang.reflect.Field field = net.minecraftforge.fml.common.network.FMLEventChannel.class.getDeclaredField("eventBus");
            field.setAccessible(true);
            return (EventBus) field.get(channel);
        } catch (ReflectiveOperationException e) {
            LogManager.getLogger("Portium/1.7.10").error("Couldn't reach the bus of network channel {}", channel, e);
            return null;
        }
    }

    public static void register(EventBus bus, Object handler) {
        boolean isClass = handler instanceof Class;
        Class<?> type = isClass ? (Class<?>) handler : handler.getClass();
        for (Method method : type.getDeclaredMethods()) {
            SubscribeEvent annotation = method.getAnnotation(SubscribeEvent.class);
            if (annotation == null) continue;
            if (isClass != Modifier.isStatic(method.getModifiers()) || method.getParameterTypes().length != 1 || !Event.class.isAssignableFrom(method.getParameterTypes()[0])) {
                LogManager.getLogger("Portium/1.7.10").warn("{} can't be an event handler", method);
                continue;
            }
            addListener(bus, method.getParameterTypes()[0], isClass ? null : handler, method, annotation.priority(), annotation.receiveCanceled());
        }
    }

    /** Events in which a mod draws: skipped while the mods' drawing is off (see Mods107.rendering). */
    private static boolean drawingEvent(Class<?> type) {
        String name = type.getName();
        return name.startsWith("net.minecraftforge.client.event.Render") || name.equals("net.minecraftforge.client.event.DrawBlockHighlightEvent")
                || name.startsWith("net.minecraftforge.client.event.TextureStitchEvent") || name.equals("net.minecraftforge.fml.common.gameevent.TickEvent$RenderTickEvent")
                || name.startsWith("net.minecraftforge.client.event.GuiScreenEvent$DrawScreenEvent") || name.startsWith("net.minecraftforge.client.event.EntityViewRenderEvent");
    }

    private static void addListener(EventBus bus, Class<?> eventType, Object target, Method method, EventPriority priority, boolean receiveCanceled) {
        if (!com.michaelsebero.portium.mods107.Mods107.rendering() && drawingEvent(eventType)) {
            org.apache.logging.log4j.LogManager.getLogger("Portium/1.7.10").info("Not drawing with {}.{} ({}): the 1.7.10 mods' drawing is off",
                    method.getDeclaringClass().getSimpleName(), method.getName(), eventType.getSimpleName());
            return;
        }
        try {
            if (busId == null) {
                busId = EventBus.class.getDeclaredField("busID");
                busId.setAccessible(true);
            }
            // As 1.12's bus finds the list: through an instance made with the default constructor Forge gives every event class.
            java.lang.reflect.Constructor<?> constructor;
            try {
                constructor = eventType.getConstructor();
            } catch (LinkageError e) {
                // A client event (its constructors take client classes) on a dedicated server: it never fires here.
                org.apache.logging.log4j.LogManager.getLogger("Portium/1.7.10").debug("{} listens to {}, a client event: not on this server",
                        method, eventType.getSimpleName());
                return;
            }
            constructor.setAccessible(true);
            ListenerList listeners = ((Event) constructor.newInstance()).getListenerList();
            method.setAccessible(true);
            boolean drawing = drawingEvent(eventType);
            String what = method.getDeclaringClass().getSimpleName() + "." + method.getName();
            int[] failures = new int[1];
            IEventListener listener = event -> {
                if (event.isCancelable() && event.isCanceled() && !receiveCanceled) return;
                if (drawing) {
                    // A mod drawing: guarded (GL state put back; switched off if it fails or is slow again and again).
                    com.michaelsebero.portium.mods107.client.DrawGuard107.run(method, what, () -> {
                        try {
                            method.invoke(target, event);
                        } catch (InvocationTargetException e) {
                            if (e.getCause() instanceof RuntimeException) throw (RuntimeException) e.getCause();
                            if (e.getCause() instanceof Error) throw (Error) e.getCause();
                            throw new RuntimeException(e.getCause());
                        } catch (IllegalAccessException e) {
                            throw new RuntimeException(e);
                        }
                    });
                    return;
                }
                if (failures[0] >= SWITCH_OFF_AFTER) return;
                try {
                    method.invoke(target, event);
                    failures[0] = 0;
                } catch (InvocationTargetException e) {
                    Throwable cause = e.getCause();
                    // Out of memory and the like still end the game; a mod's handler failing on something Portium
                    // doesn't provide yet (or a bug of its own) is logged, and switched off if it keeps failing.
                    if (cause instanceof VirtualMachineError || cause instanceof ThreadDeath) throw (Error) cause;
                    failed(what, eventType, cause, failures);
                } catch (IllegalAccessException e) {
                    failed(what, eventType, e, failures);
                }
            };
            listeners.register(busId.getInt(bus), priority, listener);
        } catch (ReflectiveOperationException e) {
            LogManager.getLogger("Portium/1.7.10").error("Couldn't register the handler {}", method, e);
        }
    }

    private EventShims107() {}

    /** How many failures in a row switch a 1.7.10 mod's event handler off (as the 1.16 layer does). */
    private static final int SWITCH_OFF_AFTER = 20;

    private static void failed(String what, Class<?> eventType, Throwable cause, int[] failures) {
        failures[0]++;
        org.apache.logging.log4j.Logger log = LogManager.getLogger("Portium/1.7.10");
        if (failures[0] == 1) {
            log.error("1.7.10 mod problem: event handler {} for {} failed (it keeps running)", what, eventType.getSimpleName(), cause);
            com.michaelsebero.portium.diagnostics.ProblemReport.record("1.7.10 event handler " + what + " for " + eventType.getSimpleName() + " failed (it keeps running)", cause);
        } else if (failures[0] == SWITCH_OFF_AFTER) {
            log.error("1.7.10 mod problem: event handler {} for {} failed {} times in a row and was switched off", what, eventType.getSimpleName(), SWITCH_OFF_AFTER, cause);
        }
    }
}
