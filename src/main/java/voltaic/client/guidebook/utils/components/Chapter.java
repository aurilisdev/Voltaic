package voltaic.client.guidebook.utils.components;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import net.minecraft.network.chat.MutableComponent;
import voltaic.client.guidebook.utils.pagedata.AbstractWrapperObject;
import voltaic.client.guidebook.utils.pagedata.OnClick;
import voltaic.client.guidebook.utils.pagedata.OnKeyPress;
import voltaic.client.guidebook.utils.pagedata.OnTooltip;
import voltaic.client.guidebook.utils.pagedata.graphics.AbstractGraphicWrapper;
import voltaic.client.guidebook.utils.pagedata.text.TextWrapperObject;

/**
 * A simple data-wrapping class that contains a logo, a name, and the content
 * associated with it
 * 
 * @author skip999
 *
 */
public abstract class Chapter {

    private int startPage = 0;
    public List<AbstractWrapperObject<?>> pageData = new ArrayList<>();
    public final Module module;

    public Chapter(Module module) {
	addData();
	this.module = module;
    }

    public void setStartPage(int page) {
	startPage = page;
    }

    public int getStartPage() {
	return startPage;
    }

    public abstract void addData();

    public abstract AbstractGraphicWrapper<?> getLogo();

    public abstract MutableComponent getTitle();

    protected void blankLine() {
	pageData.add(TextWrapperObject.BLANK_LINE);
    }

    public @Nullable OnTooltip onTooltip() {
	return null;
    }

    public @Nullable OnClick onClick() {
	return null;
    }

    public @Nullable OnKeyPress onKeyPress() {
	return null;
    }

}
