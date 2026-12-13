package dev.cloudfl4re.monopyro.command;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.cloudfl4re.monopyro.api.Parameter;
import dev.cloudfl4re.monopyro.block.DeviceEntity;
import dev.cloudfl4re.monopyro.server.Stage;
import dev.cloudfl4re.monopyro.server.StageError;
import dev.cloudfl4re.monopyro.server.Stages;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.function.ToIntFunction;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import static com.mojang.brigadier.arguments.StringArgumentType.getString;

final class StageActions {
    static int console(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        var player = context.getSource().getPlayerOrException();
        return run(context, stage -> {
            stage.desks().open(player);
            return 1;
        }, false);
    }

    static int fireAt(CommandContext<CommandSourceStack> context) {
        return run(context, stage -> stage.operate("fire", targets(context, stage, false), new CompoundTag()), true);
    }

    static int fireGroups(CommandContext<CommandSourceStack> context) {
        return run(context, stage -> {
            var names = Arrays.stream(getString(context, "groups").strip().split(" +")).map(StageActions::groupName).toList();
            return stage.operate("fire", stage.inGroups(names), new CompoundTag());
        }, true);
    }

    static int configure(CommandContext<CommandSourceStack> context, boolean group) {
        return run(context, stage -> {
            var devices = targets(context, stage, group);
            String key = getString(context, "key").toLowerCase(Locale.ROOT);
            String value = getString(context, "value");
            if (key.equals("name")) return stage.rename(devices, value);
            if (Arrays.stream(Parameter.values()).noneMatch(p -> p.key().equals(key)
                    && devices.stream().anyMatch(d -> p.applies(d.kind())))) throw new StageError("parameter");
            var patch = new CompoundTag();
            patch.putString(key, value);
            return stage.operate("save", devices, patch);
        }, true);
    }

    static int list(CommandContext<CommandSourceStack> context) {
        return run(context, stage -> {
            context.getSource().sendSuccess(() -> Component.translatable("monopyro.groups", stage.groups().size(),
                    String.join(", ", stage.groups())), false);
            return stage.groups().size();
        }, false);
    }

    static int group(CommandContext<CommandSourceStack> context, String action) {
        return run(context, stage -> {
            String name = groupName(getString(context, "name"));
            Collection<DeviceEntity> devices = switch (action) {
                case "add", "remove" -> targets(context, stage, false);
                case "area" -> stage.area(BlockPosArgument.getBlockPos(context, "from"), BlockPosArgument.getBlockPos(context, "to"));
                default -> List.of();
            };
            return stage.group(action, name, devices);
        }, true);
    }

    private static String groupName(String raw) {
        String name = raw.strip();
        if (name.length() > 1 && name.startsWith("\"") && name.endsWith("\"")) return name.substring(1, name.length() - 1);
        return name;
    }

    private static Collection<DeviceEntity> targets(CommandContext<CommandSourceStack> context, Stage stage, boolean group) {
        return group ? stage.inGroups(List.of(getString(context, "name"))) : List.of(stage.at(BlockPosArgument.getBlockPos(context, "pos")));
    }

    private static int run(CommandContext<CommandSourceStack> context, ToIntFunction<Stage> operation, boolean inform) {
        try {
            var level = context.getSource().getLevel();
            if (level == null) throw new StageError("not_ready");
            int count = operation.applyAsInt(Stages.of(level));
            if (inform) context.getSource().sendSuccess(() -> Component.translatable("monopyro.result", count), false);
            return count;
        } catch (StageError error) {
            context.getSource().sendFailure(error.component());
            return 0;
        }
    }

    private StageActions() {}
}
