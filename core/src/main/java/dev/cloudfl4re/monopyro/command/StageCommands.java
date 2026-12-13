package dev.cloudfl4re.monopyro.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.cloudfl4re.monopyro.api.StageAccess;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

public final class StageCommands {
    public static void register(RegisterCommandsEvent event) {
        var root = literal("monopyro").requires(StageAccess::manage);
        root.then(literal("console").executes(StageActions::console));
        root.then(literal("fire")
                .then(literal("at").then(argument("pos", BlockPosArgument.blockPos()).executes(StageActions::fireAt)))
                .then(literal("group").then(argument("groups", StringArgumentType.greedyString())
                        .suggests(StageSuggestions::multi).executes(StageActions::fireGroups))));
        root.then(literal("set").then(set(false)).then(set(true)));
        root.then(group());
        event.getDispatcher().register(root);
    }

    private static LiteralArgumentBuilder<CommandSourceStack> set(boolean byGroup) {
        var option = argument("key", StringArgumentType.word()).suggests(StageSuggestions::keys)
                .then(argument("value", StringArgumentType.greedyString()).suggests(StageSuggestions::values)
                        .executes(ctx -> StageActions.configure(ctx, byGroup)));
        if (byGroup) return literal("group").then(argument("name", StringArgumentType.string()).suggests(StageSuggestions::groups).then(option));
        return literal("at").then(argument("pos", BlockPosArgument.blockPos()).then(option));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> group() {
        var root = literal("group");
        root.then(literal("list").executes(StageActions::list));
        root.then(literal("create").then(argument("name", StringArgumentType.greedyString())
                .executes(ctx -> StageActions.group(ctx, "create"))));
        root.then(literal("delete").then(argument("name", StringArgumentType.string()).suggests(StageSuggestions::groups)
                .executes(ctx -> StageActions.group(ctx, "delete"))));
        for (String action : List.of("add", "remove")) {
            root.then(literal(action).then(argument("name", StringArgumentType.string()).suggests(StageSuggestions::groups)
                    .then(argument("pos", BlockPosArgument.blockPos()).executes(ctx -> StageActions.group(ctx, action)))));
        }
        root.then(literal("area").then(argument("name", StringArgumentType.string()).suggests(StageSuggestions::groups)
                .then(argument("from", BlockPosArgument.blockPos()).then(argument("to", BlockPosArgument.blockPos())
                        .executes(ctx -> StageActions.group(ctx, "area"))))));
        return root;
    }

    private StageCommands() {}
}
