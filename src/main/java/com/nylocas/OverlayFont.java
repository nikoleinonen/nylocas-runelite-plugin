package com.nylocas;

import java.util.Objects;
import net.runelite.client.config.FontType;

final class OverlayFont
{
	private static volatile FontType interfaceFont = FontType.REGULAR;

	private OverlayFont()
	{
	}

	static void setInterfaceFont(FontType font)
	{
		interfaceFont = font != null ? font : FontType.REGULAR;
	}

	static FontType interfaceFont()
	{
		FontType font = interfaceFont;
		return font != null ? font : FontType.REGULAR;
	}

	static boolean same(FontType left, FontType right)
	{
		if (left == right)
		{
			return true;
		}
		if (left == null || right == null)
		{
			return false;
		}
		return left.getSize() == right.getSize()
			&& left.isBold() == right.isBold()
			&& left.isItalic() == right.isItalic()
			&& Objects.equals(left.getFamily(), right.getFamily());
	}

	static FontType chosen(boolean override, FontType pluginFont, FontType clientFont)
	{
		if (override && pluginFont != null)
		{
			return pluginFont;
		}
		return clientFont != null ? clientFont : FontType.REGULAR;
	}
}
