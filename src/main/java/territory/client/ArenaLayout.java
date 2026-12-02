package territory.client;
import java.awt.geom.Rectangle2D;
/** Logical 60 x 40 board fits inside a dedicated arena band, never the HUD bands. */
record ArenaLayout(Rectangle2D.Double board,double cell,int top,int bottom){
 static ArenaLayout fit(int width,int height,boolean local){
  int top=112,bottom=local?160:112;double cell=Math.max(.1,Math.min((width-64)/60.0,(height-top-bottom-24)/40.0));
  return new ArenaLayout(new Rectangle2D.Double((width-60*cell)/2,top+(height-top-bottom-40*cell)/2,60*cell,40*cell),cell,top,height-bottom);
 }
}