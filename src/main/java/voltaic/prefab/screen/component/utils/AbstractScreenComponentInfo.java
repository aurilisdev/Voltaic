package voltaic.prefab.screen.component.utils;

import java.util.Collections;
import java.util.List;

import net.minecraft.util.FormattedCharSequence;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import voltaic.api.screen.ITexture;
import voltaic.api.screen.component.TextPropertySupplier;
import voltaic.prefab.screen.component.ScreenComponentGeneric;

@OnlyIn(Dist.CLIENT)
public abstract class AbstractScreenComponentInfo extends ScreenComponentGeneric {
    public static final TextPropertySupplier EMPTY = Collections::emptyList;
    public static final int SIZE = 26;
    protected TextPropertySupplier infoHandler;

    public AbstractScreenComponentInfo(ITexture texture, TextPropertySupplier infoHandler, int x, int y) {
	super(texture, x, y);
	this.infoHandler = infoHandler;
	onTooltip((graphics, component, xAxis, yAxis) -> graphics.setTooltipForNextFrame(
		requireScreen().getFontRenderer(), getInfo(infoHandler.getInfo()), xAxis, yAxis));
    }

    protected abstract List<? extends FormattedCharSequence> getInfo(List<? extends FormattedCharSequence> list);

}