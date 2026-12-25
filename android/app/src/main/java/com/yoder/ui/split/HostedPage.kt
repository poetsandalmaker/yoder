package com.yoder.ui.split

/**
 * A page the split hosts in its panel. The panel stops short of the scroll column, but a modal
 * page has to shade the whole screen, column included — so the host says how far the page's own
 * frame has to reach.
 */
interface HostedPage {
    var shadeReach: Int
}
