import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.time.LocalDate;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
import static java.nio.file.Files.*;

public class Checks {
    static int count;
    static void check(boolean ok) { if(!ok) throw new AssertionError("Check "+(count+1)); count++; }
    static void layout(Container c) {
        c.doLayout();
        for(Component child:c.getComponents()) if(child instanceof Container sub) layout(sub);
    }
    static void snapshot(CampusFind panel, String path) throws Exception {
        panel.setSize(1000,620); layout(panel);
        BufferedImage image = new BufferedImage(1000,620,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON); panel.printAll(g); g.dispose();
        ImageIO.write(image,"png",Path.of(path).toFile());
    }
    static void run(String[] args) throws Exception {
        Path dir=createTempDirectory("campus-test"), file=dir.resolve("test.tsv");
        Registry db=new Registry(file);
        check(db.all().isEmpty());
        var date=LocalDate.of(2026,12,18);
        var lost=Registry.Kind.Lost; var found=Registry.Kind.Found;
        var tech=Registry.Category.Electronics;
        var a=new Registry.Item(lost,"Black headphones",tech,"Library",date,false);
        var b=new Registry.Item(found,"Black headset",tech,"Library entrance",date,false);
        var c=new Registry.Item(found,"Silver phone",tech,"Café",date,false);
        var d=new Registry.Item(lost,"Blue backpack",Registry.Category.Bags,"Hall B",date,false);
        var e=new Registry.Item(found,"Key ring",Registry.Category.Keys,"Lab 2",date,true);
        for(var item:java.util.List.of(a,b,c,d,e)) db.change(-1,item);
        check(db.all().equals(new Registry(file).all()));
        check(a.candidate(b)); check(!a.candidate(a)); check(!a.candidate(b.toggle()));
        check(!d.candidate(b)); check(!a.toggle().candidate(c));
        for(String bad:new String[]{"   ","a\tb","a".repeat(61)}) {
            try {new Registry.Item(lost,bad,tech,"Hall",date,false);throw new AssertionError();}
            catch(IllegalArgumentException expected){check(true);}
        }
        CampusFind.style();
        CampusFind ui=new CampusFind(db);
        check(ui.table.getRowCount()==5);
        ui.table.setRowSelectionInterval(0,0);
        if(args.length>0) snapshot(ui,args[0]+"/register.png");
        ui.matches(); check(ui.visible.equals(java.util.List.of(1,2)));
        if(args.length>0) snapshot(ui,args[0]+"/matches.png");
        ui.search.setText("CAFÉ"); check(ui.visible.equals(java.util.List.of(2)));
        ui.table.setRowSelectionInterval(0,0); ui.toggle.doClick();
        check(db.all().get(2).closed() && !db.all().get(0).closed());
        ui.view.setSelectedIndex(4); check(ui.visible.size()==2);
        ui.table.setRowSelectionInterval(0,0); ui.toggle.doClick();
        check(db.all().get(2).equals(c));
        ui.commit(0,b); check(new Registry(file).all().get(0).equals(b));
        ui.commit(0,null);check(new Registry(file).all().size()==4);
        writeString(file,"invalid");
        try {new Registry(file); throw new AssertionError();}
        catch(java.io.IOException expected){check(readString(file).equals("invalid"));}
        delete(file);delete(dir);
        try {db.change(-1,a); throw new AssertionError();}
        catch(java.io.IOException expected){check(db.all().size()==4);}
        System.out.println(count+" checks passed");
    }
    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(()->{try{run(args);}catch(Exception ex){throw new RuntimeException(ex);}});
    }
}
