package tomeko.hyinfo.event;

//? if 1.8.9 {
/*public final class LevelRenderEvents {
    private LevelRenderEvents() {}

    public static final Event<AfterTranslucent> AFTER_TRANSLUCENT_FEATURES = Event.create(AfterTranslucent.class, listeners -> ctx -> {
        for (AfterTranslucent l : listeners) l.onAfterTranslucent(ctx);
    });

    @FunctionalInterface
    public interface AfterTranslucent {
        void onAfterTranslucent(RenderWorldLastEvent context);
    }
}
*///?}
