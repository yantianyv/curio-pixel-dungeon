/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.watabou.noosa.TextureFilm;

//奇物图标使用独立图集与解析器，与官方 items.png / ItemSpriteSheet 完全隔离
public class CurioSpriteSheet {

	public static final int SIZE = 32;

	public static final String TEXTURE = "sprites/curios.png";

	//通用 16px 槽位（背包格/快捷栏/地面堆）中的渲染缩放；奇物专属界面按原生 32px 渲染
	public static final float GENERIC_SCALE = 16f / SIZE;

	//当前图集为 256x256，即每行 8 格；图集扩宽时需同步修改
	private static final int WIDTH = 8;

	public static TextureFilm film = new TextureFilm( TEXTURE, SIZE, SIZE );

	private static int xy( int x, int y ){
		x -= 1; y -= 1;
		return x + WIDTH*y;
	}

	//默认占位图标，出现 bug 时会显示
	public static final int SOMETHING     = xy(1, 1);

	public static final int TEST_CURIO    = xy(2, 1);
}
