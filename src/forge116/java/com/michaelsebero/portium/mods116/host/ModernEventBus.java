package com.michaelsebero.portium.mods116.host;

import com.michaelsebero.portium.mods116.ModernEventSupport;
import com.michaelsebero.portium.mods116.ModernFailures;
import net.jodah.typetools.TypeResolver;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.GenericEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import javax.annotation.Nullable;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Forge 1.13's event bus API over one of Forge 1.12's event buses. Forge 1.13's event classes that 1.12 also has are
 * 1.12's for 1.13 mods (see {@code ModernMappings}), so a 1.13 mod's listener simply listens on the 1.12 bus: the main
 * bus for game events, or a bus of the mod's own for its loading events. {@code @SubscribeEvent} methods and lambda
 * listeners are found as Forge 1.13 finds them.
 */
public final class ModernEventBus implements IEventBus {

    private final Object bus;
    private final Map<Object, List<Object>> listeners = new ConcurrentHashMap<>();

    public ModernEventBus(Object bus) {
        this.bus = bus;
    }

    @Override
    public void register(Object target) {
        boolean statics = target instanceof Class;
        Class<?> type = statics ? (Class<?>) target : target.getClass();
        List<Object> added = new ArrayList<>();
        for (Method method : type.getMethods()) {
            if (Modifier.isStatic(method.getModifiers()) != statics || !method.isAnnotationPresent(SubscribeEvent.class)) continue;
            Class<?>[] parameters = method.getParameterTypes();
            if (parameters.length != 1 || !ModernEventSupport.isEvent(parameters[0])) {
                throw new IllegalArgumentException("@SubscribeEvent method " + method + " must take one event");
            }
            SubscribeEvent subscription = method.getAnnotation(SubscribeEvent.class);
            MethodHandle handle;
            try {
                method.setAccessible(true);
                handle = MethodHandles.lookup().unreflect(method);
            } catch (IllegalAccessException | SecurityException e) {
                throw new IllegalArgumentException("Can't call " + method, e);
            }
            MethodHandle invoker = statics ? handle : handle.bindTo(target);
            Listener listener = new Listener(method.getDeclaringClass().getName() + "." + method.getName(), event -> {
                try {
                    invoker.invoke(event);
                } catch (RuntimeException | Error e) {
                    throw e;
                } catch (Throwable e) {
                    throw new RuntimeException(e);
                }
            });
            added.add(ModernEventSupport.register(this.bus, parameters[0], subscription.priority().name(), subscription.receiveCanceled(),
                    genericFilter(genericParameter(method)), listener::invoke));
        }
        this.listeners.computeIfAbsent(target, key -> new ArrayList<>()).addAll(added);
    }

    /** The listener's event type with its type arguments, or (a signature that can't be read: it names a class that takes none) the plain class. */
    private static java.lang.reflect.Type genericParameter(Method method) {
        try {
            return method.getGenericParameterTypes()[0];
        } catch (java.lang.reflect.GenericSignatureFormatError | java.lang.reflect.MalformedParameterizedTypeException | TypeNotPresentException e) {
            return method.getParameterTypes()[0];
        }
    }

    /**
     * A 1.13 mod's event listener. One that fails (most often reaching what Portium doesn't provide of 1.13 yet, or
     * left without what its mod's failed setup would have made) is reported and switched off, rather than failing
     * whatever posted the event, every time.
     */
    private static final class Listener {

        private final String name;
        private final Consumer<Object> target;
        private volatile boolean off;

        private static final int SWITCH_OFF_AFTER = 20;

        Listener(String name, Consumer<Object> target) {
            this.name = name;
            this.target = target;
        }

        /** Failures in a row; a listener that fails this often is switched off. */
        private int failures;
        private boolean reported;

        void invoke(Object event) {
            if (this.off) return;
            try {
                this.target.accept(event);
                this.failures = 0;
            } catch (LinkageError | RuntimeException e) {
                // A listener reading its mod's registry object before its mod registered it: 1.12 makes item stacks
                // (and so posts their capability events) earlier than 1.16 did, while mods are still registering
                // (Supplementaries' sack). Not the listener's fault, and it works once the object is there: not
                // counted, nor reported.
                if (notRegisteredYet(e)) return;
                // Often a listener reaching what 1.12 lacks. One that fails now and then (Create's client tick, when
                // a machine's sound stops) keeps running, as its other work matters; one that fails every time is
                // switched off. Either way the game goes on, and the first failure is reported.
                if (++this.failures >= SWITCH_OFF_AFTER) {
                    this.off = true;
                    ModernFailures.add("Event listener " + this.name + " for " + eventName(event) + " failed "
                            + SWITCH_OFF_AFTER + " times in a row and was switched off", e);
                } else if (!this.reported) {
                    this.reported = true;
                    ModernFailures.add("Event listener " + this.name + " for " + eventName(event) + " failed (it keeps running)", e);
                }
            }
        }
    }

    /** Whether a failure is Forge's "Registry Object not present" (a mod's RegistryObject read before it is filled). */
    private static boolean notRegisteredYet(Throwable failure) {
        if (!(failure instanceof NullPointerException) || failure.getMessage() == null || !failure.getMessage().startsWith("Registry Object not present")) {
            return false;
        }
        return !com.michaelsebero.portium.mods116.host.ModernHost.registriesDone();
    }

    /**
     * An event's short name. {@code getSimpleName} can't be used: a Forge 1.16 event nested in an event class Forge
     * 1.12 has too (PlayerEvent) has an outer class that doesn't list it, which the JVM refuses to look up.
     */
    static String eventName(Object event) {
        String name = event.getClass().getName();
        return name.substring(Math.max(name.lastIndexOf('.'), name.lastIndexOf('$')) + 1);
    }

    /** For a generic event, the class its generic type argument names. */
    @Nullable
    private static Class<?> genericFilter(Type parameter) {
        if (!(parameter instanceof ParameterizedType)) return null;
        Type argument = ((ParameterizedType) parameter).getActualTypeArguments()[0];
        if (argument instanceof ParameterizedType) argument = ((ParameterizedType) argument).getRawType();
        return argument instanceof Class ? (Class<?>) argument : null;
    }

    @Override
    public <T extends Event> void addListener(Consumer<T> consumer) {
        addListener(EventPriority.NORMAL, consumer);
    }

    @Override
    public <T extends Event> void addListener(EventPriority priority, Consumer<T> consumer) {
        addListener(priority, false, consumer);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends Event> void addListener(EventPriority priority, boolean receiveCanceled, Consumer<T> consumer) {
        addListener(priority, receiveCanceled, (Class<T>) eventType(consumer), consumer);
    }

    @Override
    public <T extends Event> void addListener(EventPriority priority, boolean receiveCanceled, Class<T> type, Consumer<T> consumer) {
        add(consumer, type, priority, receiveCanceled, null);
    }

    @Override
    public <T extends GenericEvent<? extends F>, F> void addGenericListener(Class<F> filter, Consumer<T> consumer) {
        addGenericListener(filter, EventPriority.NORMAL, consumer);
    }

    @Override
    public <T extends GenericEvent<? extends F>, F> void addGenericListener(Class<F> filter, EventPriority priority, Consumer<T> consumer) {
        addGenericListener(filter, priority, false, consumer);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends GenericEvent<? extends F>, F> void addGenericListener(Class<F> filter, EventPriority priority, boolean receiveCanceled,
                                                                            Consumer<T> consumer) {
        addGenericListener(filter, priority, receiveCanceled, (Class<T>) eventType(consumer), consumer);
    }

    @Override
    public <T extends GenericEvent<? extends F>, F> void addGenericListener(Class<F> filter, EventPriority priority, boolean receiveCanceled,
                                                                            Class<T> type, Consumer<T> consumer) {
        add(consumer, type, priority, receiveCanceled, filter);
    }

    @SuppressWarnings("unchecked")
    private <T> void add(Consumer<T> consumer, Class<?> type, EventPriority priority, boolean receiveCanceled, @Nullable Class<?> filter) {
        Listener wrapped = new Listener(consumer.getClass().getName(), event -> consumer.accept((T) event));
        Object listener = ModernEventSupport.register(this.bus, type, priority.name(), receiveCanceled, filter, wrapped::invoke);
        this.listeners.computeIfAbsent(consumer, key -> new ArrayList<>()).add(listener);
    }

    /** The event type a lambda listener takes, from its generic signature, as Forge 1.13 works it out. */
    private static Class<?> eventType(Consumer<?> consumer) {
        Class<?> type = TypeResolver.resolveRawArgument(Consumer.class, consumer.getClass());
        if (type == TypeResolver.Unknown.class) throw new IllegalStateException("Can't tell which event " + consumer + " listens for");
        return type;
    }

    @Override
    public void unregister(Object target) {
        List<Object> removed = this.listeners.remove(target);
        if (removed == null) return;
        for (Object listener : removed) ModernEventSupport.unregister(this.bus, listener);
    }

    @Override
    public boolean post(Event event) {
        return ModernEventSupport.post(this.bus, event);
    }

    /** Listeners are called by 1.12's bus, which takes no dispatcher; posting with one posts as usual. */
    @Override
    public boolean post(Event event, net.minecraftforge.eventbus.api.IEventBusInvokeDispatcher dispatcher) {
        return post(event);
    }

    @Override
    public void shutdown() {}

    /** Forge 1.16 holds mod buses back until loading starts; Portium's pass events on from the start. */
    @Override
    public void start() {
    }

    /**
     * Forge 1.16's {@code event.getListenerList()}, which 1.12's events (the ones 1.16 events are here) don't have; mods
     * ask it only to refresh a bus's listener cache (Registrate), which Portium's buses don't keep. An empty list.
     */
    public static net.minecraftforge.eventbus.ListenerList listenerList(net.minecraftforge.eventbus.api.Event event) {
        return new net.minecraftforge.eventbus.ListenerList();
    }
}
