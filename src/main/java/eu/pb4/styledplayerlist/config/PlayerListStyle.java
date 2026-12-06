package eu.pb4.styledplayerlist.config;

import eu.pb4.placeholders.api.PlaceholderContext;
import eu.pb4.placeholders.api.ServerPlaceholderContext;
import eu.pb4.placeholders.api.node.TextNode;
import eu.pb4.predicate.api.BuiltinPredicates;
import eu.pb4.predicate.api.MinecraftPredicate;
import eu.pb4.predicate.api.PredicateContext;
import eu.pb4.styledplayerlist.config.data.StyleData;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionLevel;

public class PlayerListStyle {
    public final String id;
    public final String name;

    public final AnimatedText header;
    public final AnimatedText footer;

    public final int updateRate;

    public final boolean hidden;
    private final MinecraftPredicate require;

    public PlayerListStyle(String id, StyleData data) {
        this.id = id;
        this.name = data.name;
        this.updateRate = data.updateRate;

        this.header = AnimatedText.from(data.header, data.legacyJoinBehaviour == Boolean.TRUE);
        this.footer = AnimatedText.from(data.footer, data.legacyJoinBehaviour == Boolean.TRUE);
        this.hidden = data.hidden;
        this.require = data.require != null ? data.require : BuiltinPredicates.operatorLevel(PermissionLevel.ALL);
    }

    public boolean hasPermission(ServerPlayer player) {
        return this.require.test(PredicateContext.of(player)).success();
    }

    public boolean hasPermission(CommandSourceStack source) {
        return this.require.test(PredicateContext.of(source)).success();
    }

    public boolean hasPermission(SuggestionContext source) {
        PredicateContext predicateContext;
        if (source.entity() != null) {
            predicateContext = PredicateContext.of(source.entity());
        } else {
            predicateContext = PredicateContext.of(source.server());
        }

        return this.require.test(predicateContext).success();
    }

    public Component getHeader(ServerPlaceholderContext context, int tick) {
        return this.header.getFor(tick).toComponent(context);
    }

    public Component getFooter(ServerPlaceholderContext context, int tick) {
        return this.footer.getFor(tick).toComponent(context);
    }

    public interface AnimatedText {
        TextNode getFor(int tick);

        static AnimatedText from(StyleData.ElementList elementList, boolean legacy) {
            if (elementList.values.isEmpty()) {
                return AnimatedText.of(TextNode.empty());
            }

            var joiner = legacy ? "\n" : "\n<r>";

            if (elementList.values.size() == 1) {
                return AnimatedText.of(Config.PARSER.parseNode(String.join(joiner, elementList.values.get(0))));
            } else {
                var list = new ArrayList<TextNode>();
                for (var x : elementList.values) {
                    list.add(Config.PARSER.parseNode(String.join(joiner, x)));
                }
                return of(list, Math.max(elementList.changeRate, 1));
            }
        }

        static AnimatedText of(TextNode node) {
            return x -> node;
        }

        static AnimatedText of(List<TextNode> node, int time) {
            return x -> node.get((x / time) % node.size());
        }
    }
}
