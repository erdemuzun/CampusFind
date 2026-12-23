import javax.swing.*;
import javax.swing.table.*;
import javax.swing.event.*;
import java.awt.*;
import java.io.IOException;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.ArrayList;
import static javax.swing.JOptionPane.*;

public class CampusFind extends JPanel {
    final Registry db;
    final JTextField search = new JTextField(21);
    final JComboBox<String> view = new JComboBox<>(new String[]{"All reports","Open","Lost","Found","Returned"});
    final JLabel summary = new JLabel(), status = new JLabel();
    final DefaultTableModel model = new DefaultTableModel(
        new String[]{"Report","Item","Category","Location","Reported","Status"},0) {
        public boolean isCellEditable(int row,int column) { return false; }
    };
    final JTable table = new JTable(model);
    // Map displayed rows back to records, including duplicate or filtered entries.
    final ArrayList<Integer> visible = new ArrayList<>();
    final Color navy = new Color(21,43,68), teal = new Color(0,107,98);
    final JButton toggle = button("Mark returned",this::toggle);
    static void style() {
        UIManager.put("Button.font",new Font("SansSerif",Font.BOLD,14));
        UIManager.put("Label.font",new Font("SansSerif",Font.PLAIN,15));
        UIManager.put("ComboBox.font",new Font("SansSerif",Font.PLAIN,14));
        UIManager.put("TextField.font",new Font("SansSerif",Font.PLAIN,15));
    }
    JButton button(String title,Runnable action) {
        JButton b = new JButton(title);
        b.setBackground(Color.WHITE);
        b.setForeground(navy);
        b.setFocusPainted(true);
        b.setMargin(new Insets(8,13,8,13));
        b.addActionListener(e -> action.run());
        return b;
    }
    JPanel bar() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT,8,5));
        p.setOpaque(false);
        return p;
    }
    CampusFind(Registry registry) {
        db = registry;
        setLayout(new BorderLayout(0,14));
        setBackground(new Color(244,247,249));
        setBorder(BorderFactory.createEmptyBorder(22,24,18,24));
        JPanel top = new JPanel(new BorderLayout(0,14));
        top.setOpaque(false);
        JPanel banner = new JPanel(new BorderLayout());
        banner.setBorder(BorderFactory.createEmptyBorder(20,22,20,22));
        banner.setBackground(navy);
        JLabel title = new JLabel("CampusFind");
        title.setFont(new Font("SansSerif",Font.BOLD,31));
        title.setForeground(Color.WHITE);
        summary.setForeground(new Color(171,242,224));
        summary.setFont(new Font("SansSerif",Font.BOLD,16));
        banner.add(title,"West"); banner.add(summary,"East");
        top.add(banner,"North");
        JPanel tools = bar();
        tools.add(new JLabel("Search")); tools.add(search); tools.add(view);
        tools.add(button("Clear",this::clear));
        JButton add = button("+ New report",() -> editor(-1));
        add.setBackground(teal); add.setForeground(Color.WHITE); tools.add(add);
        top.add(tools,"South"); add(top,"North");
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setPreferredSize(new Dimension(0,38));
        table.getTableHeader().setFont(new Font("SansSerif",Font.BOLD,14));
        table.setRowHeight(44); table.setShowGrid(false);
        table.setFont(new Font("SansSerif",Font.PLAIN,15));
        int[] widths = {95,210,140,180,130,110};
        for(int i=0;i<widths.length;i++) table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        table.setDefaultRenderer(Object.class,new DefaultTableCellRenderer(){
            public Component getTableCellRendererComponent(JTable t,Object value,boolean selected,
                    boolean focus,int row,int col) {
                putClientProperty("html.disable",Boolean.TRUE);
                super.getTableCellRendererComponent(t,value,selected,focus,row,col);
                setText(value.toString());
                setBorder(BorderFactory.createEmptyBorder(0,10,0,4));
                setBackground(selected ? new Color(208,241,235) :
                    row%2==0 ? Color.WHITE : new Color(245,248,251));
                setForeground(col==0 && value.equals("Lost") ? new Color(167,66,20) :
                    col==0 || col==5 ? teal : navy);
                return this;
            }
        });
        JScrollPane scroll = new JScrollPane(table);
        scroll.setColumnHeaderView(table.getTableHeader());
        scroll.getViewport().setBackground(Color.WHITE);
        add(scroll,"Center");
        JPanel bottom = new JPanel(new BorderLayout()); bottom.setOpaque(false);
        JPanel actions = bar();
        actions.add(button("Find matches",this::matches));
        actions.add(button("Edit",() -> {int i=selected(); if(i>=0) editor(i);}));
        actions.add(toggle);
        actions.add(button("Delete",() -> {
            int i=selected();
            if(i>=0 && showConfirmDialog(this,"Delete this report?","Confirm deletion",
                    YES_NO_OPTION)==YES_OPTION) commit(i,null);
        }));
        bottom.add(actions,"North"); bottom.add(status,"South"); add(bottom,"South");
        search.getDocument().addDocumentListener(new DocumentListener(){
            public void insertUpdate(DocumentEvent e){refresh(null);}
            public void removeUpdate(DocumentEvent e){refresh(null);}
            public void changedUpdate(DocumentEvent e){refresh(null);}
        });
        view.addActionListener(e -> refresh(null));
        table.getSelectionModel().addListSelectionListener(e -> {
            int row=table.getSelectedRow();
            toggle.setText(row>=0 && row<visible.size() && db.all().get(visible.get(row)).closed()
                ? "Reopen" : "Mark returned");
        });
        refresh(null);
    }
    int selected() {
        int row=table.getSelectedRow();
        if(row<0) {status.setText("Select a report first."); return -1;}
        return visible.get(row);
    }
    void clear() { search.setText(""); view.setSelectedIndex(0); refresh(null); }
    void matches() {
        int i=selected();
        if(i<0) return;
        Registry.Item item=db.all().get(i);
        if(item.closed()) { status.setText("Choose an open report to find matches."); return; }
        clear(); refresh(item);
    }
    void refresh(Registry.Item source) {
        table.clearSelection(); model.setRowCount(0); visible.clear();
        int lost=0,found=0,returned=0;
        for(int i=0;i<db.all().size();i++) {
            Registry.Item r=db.all().get(i);
            if(r.closed()) returned++; else if(r.kind()==Registry.Kind.Lost) lost++; else found++;
            boolean include=switch(view.getSelectedIndex()) {
                case 1 -> !r.closed();
                case 2 -> r.kind()==Registry.Kind.Lost;
                case 3 -> r.kind()==Registry.Kind.Found;
                case 4 -> r.closed();
                default -> true;
            };
            if(source!=null ? !source.candidate(r) : !include || !r.contains(search.getText())) continue;
            visible.add(i);
            model.addRow(new Object[]{r.kind(),r.name(),r.category(),r.place(),r.date(),r.closed()?"Returned":"Open"});
        }
        summary.setText(lost+" open lost     /     "+found+" open found     /     "+returned+" returned");
        status.setText(source!=null ? visible.size()+" possible matches for "+source.name()+". Verify details before return. Clear to reset."
            : db.all().isEmpty() ? "Choose New report to register a lost or found item."
            : visible.size()+" reports shown. Select a row to manage it.");
    }
    void toggle() {int i=selected(); if(i>=0) commit(i,db.all().get(i).toggle());}
    void commit(int i, Registry.Item item) {
        try {db.change(i,item); clear();}
        catch(IOException ex) {showMessageDialog(this,"Cannot save. Check folder permissions. Your change was not saved.");}
    }
    void editor(int i) {
        Registry.Item old=i<0?null:db.all().get(i);
        JTextField name=new JTextField(old==null?"":old.name(),22);
        JTextField place=new JTextField(old==null?"":old.place(),22);
        var kind=new JComboBox<>(Registry.Kind.values());
        var category=new JComboBox<>(Registry.Category.values());
        if(old!=null){kind.setSelectedItem(old.kind()); category.setSelectedItem(old.category());}
        Object[] fields={"Report type",kind,"Item and identifying details",name,"Category",category,"Location",place};
        while(showConfirmDialog(this,fields,i<0?"New report":"Edit report",OK_CANCEL_OPTION,PLAIN_MESSAGE)==OK_OPTION) {
            try {
                commit(i,new Registry.Item((Registry.Kind)kind.getSelectedItem(),name.getText(),
                    (Registry.Category)category.getSelectedItem(),place.getText(),
                    old==null?LocalDate.now():old.date(),old!=null && old.closed()));
                return;
            } catch(IllegalArgumentException ex) { showMessageDialog(this,ex.getMessage()); }
        }
    }
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            style();
            Path file=Path.of(System.getProperty("user.home"),"campusfind.tsv");
            try {
                JFrame frame=new JFrame("CampusFind | Lost and Found");
                frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
                frame.setContentPane(new CampusFind(new Registry(file)));
                frame.setMinimumSize(new Dimension(890,490)); frame.setSize(1030,620);
                frame.setLocationRelativeTo(null); frame.setVisible(true);
            } catch(Exception ex) {showMessageDialog(null,"Cannot open "+file+". Check the file and permissions.\n"+ex);}
        });
    }
}
