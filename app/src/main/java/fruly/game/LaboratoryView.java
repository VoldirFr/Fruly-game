package fruly.game;

import fruly.game.MatchaProduct.Kind;

import android.annotation.SuppressLint;
import android.content.Context;
import android.opengl.GLSurfaceView;

@SuppressLint("ViewConstructor")
final class LaboratoryView extends CatalogView {
    interface Listener {
        boolean onPurchaseRequested(Kind kind);
        void onBackRequested();
    }

    LaboratoryView(Context context, PlayerProfile profile, Listener listener) {
        super(context, profile, R.string.menu_laboratory, R.string.laboratory_hint,
                OrchardStyle.PINE, listener::onBackRequested);
        for (Kind kind : Kind.values()) addBonus(context, profile, listener, kind);
    }

    static int shortName(Kind kind) {
        if (kind==Kind.FREEZE) return R.string.freeze_short;
        if (kind==Kind.FLIGHT) return R.string.flight_short;
        if (kind==Kind.NO_SUGAR) return R.string.sugar_short;
        return kind==Kind.VEGAN ? R.string.vegan_short : kind==Kind.BUCKET ? R.string.bucket_short : R.string.matcha_short;
    }

    private void addBonus(Context context, PlayerProfile profile, Listener listener, Kind kind) {
        boolean bucket=kind==Kind.BUCKET, vegan=kind==Kind.VEGAN, sugar=kind==Kind.NO_SUGAR;
        boolean frost=kind==Kind.FREEZE, fly=kind==Kind.FLIGHT;
        addProduct(new Product(context.getString(frost?R.string.freeze_name:fly?R.string.flight_name:sugar ? R.string.sugar_name : vegan ? R.string.vegan_name : bucket ? R.string.bucket_name : R.string.matcha_name),
                shortName(kind),
                frost?R.string.freeze_description:fly?R.string.flight_description:sugar ? R.string.sugar_description : vegan ? R.string.vegan_description : bucket ? R.string.bucket_description : R.string.matcha_description,
                MatchaProduct.cost(0), frost?0xff167fb1:fly?0xff8151aa:sugar ? 0xff116780 : bucket ? OrchardStyle.BERRY : 0xff22704c) {
            private int level() { return profile.bonusLevel(kind); }
            @Override String requirement() {
                int required=MatchaProduct.requiredSteps(level());
                int best=profile.getBestSteps();
                return best>=required ? null : context.getString(R.string.skin_step_progress,best,required);
            }
            @Override int price() { return MatchaProduct.cost(level()); }
            @Override GLSurfaceView preview(Context ctx) { return new LaboratoryItemView(ctx, kind); }
            @Override boolean owned() { return level() == MatchaProduct.MAX_LEVEL; }
            @Override int badgeLabel() { return R.string.bonus_max; }
            @Override int ownedLabel() { return R.string.bonus_complete; }
            @Override String details(Context ctx) {
                int n = level();
                String duration = n == 0 || owned()
                        ? ctx.getString(R.string.bonus_time, MatchaProduct.seconds(Math.max(n,1)))
                        : ctx.getString(R.string.bonus_next, MatchaProduct.seconds(n),
                                MatchaProduct.seconds(n+1), MatchaProduct.seconds(n+1)-MatchaProduct.seconds(n));
                if (vegan) {
                    duration += "  •  " + MatchaProduct.multiplier(Math.max(1,n));
                    if (n>0 && !owned()) duration += " → " + MatchaProduct.multiplier(n+1);
                }
                return super.details(ctx) + "\n\n" + duration;
            }
            @Override String action(Context ctx) {
                return level() == 0 ? super.action(ctx) : ctx.getString(R.string.bonus_upgrade, price());
            }
            @Override boolean purchase() { return listener.onPurchaseRequested(kind); }
        });
    }
}
