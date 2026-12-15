package voltaic.compatibility.jei.utils.label;

import org.jspecify.annotations.Nullable;

import net.minecraft.network.chat.Component;
import voltaic.compatibility.jei.recipecategories.AbstractRecipeCategory;
import voltaic.prefab.utilities.math.Color;

public abstract class AbstractLabelWrapper {

    private final Color color;
    private final int yPos;
    private final int xPos;
    private final boolean xIsEnd;

    public AbstractLabelWrapper(Color color, int yPos, int xPos, boolean xIsEnd) {
	this.color = color;
	this.yPos = yPos;
	this.xPos = xPos;
	this.xIsEnd = xIsEnd;
    }

    public Color getColor() {
	return color;
    }

    public int getYPos() {
	return yPos;
    }

    public int getXPos() {
	return xPos;
    }

    public boolean xIsEnd() {
	return xIsEnd;
    }

    public abstract @Nullable Component getComponent(AbstractRecipeCategory<?> category, Object recipe);
}
